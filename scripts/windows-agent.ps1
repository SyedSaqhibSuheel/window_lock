param(
    [string]$BaseUrl = "http://localhost:8080",
    [string]$ConfigPath = "$PSScriptRoot\agent-config.json",
    [switch]$Setup,
    [switch]$Once,
    [switch]$Login,
    [switch]$EnforceLock,
    [int]$IntervalSeconds = 10
)

$ErrorActionPreference = "Stop"

function Invoke-Json {
    param(
        [string]$Method,
        [string]$Uri,
        [object]$Body = $null
    )

    $params = @{
        Method = $Method
        Uri = $Uri
        ContentType = "application/json"
    }

    if ($null -ne $Body) {
        $params.Body = ($Body | ConvertTo-Json -Depth 10)
    }

    Invoke-RestMethod @params
}

function Save-AgentConfig {
    param([object]$Config)
    $Config | ConvertTo-Json -Depth 10 | Set-Content -Path $ConfigPath -Encoding UTF8
}

function Load-AgentConfig {
    if (-not (Test-Path $ConfigPath)) {
        throw "Agent config not found at $ConfigPath. Run with -Setup first."
    }
    Get-Content -Path $ConfigPath -Raw | ConvertFrom-Json
}

function Update-AgentConfig {
    param(
        [object]$Config,
        [string]$LastHandledStatus
    )

    $Config.lastHandledStatus = $LastHandledStatus
    Save-AgentConfig -Config $Config
}

function New-AgentConfig {
    $state = Invoke-Json -Method Get -Uri "$BaseUrl/api/admin/state"
    $employee = $state.employees | Where-Object { $_.status -eq "ACTIVE" } | Select-Object -First 1
    if ($null -eq $employee) {
        throw "No active employee found. Create an employee in the dashboard first."
    }

    $laptop = $state.devices |
        Where-Object { $_.employeeId -eq $employee.id -and $_.type -eq "LAPTOP" -and $_.status -eq "TRUSTED" } |
        Select-Object -First 1
    $phone = $state.devices |
        Where-Object { $_.employeeId -eq $employee.id -and $_.type -eq "PHONE" -and $_.status -eq "TRUSTED" } |
        Select-Object -First 1

    if ($null -eq $laptop -or $null -eq $phone) {
        throw "The selected employee needs one trusted laptop and one trusted phone."
    }

    [pscustomobject]@{
        baseUrl = $BaseUrl
        employeeId = $employee.id
        laptopDeviceId = $laptop.id
        phoneDeviceId = $phone.id
        employeeName = $employee.displayName
        laptopName = $laptop.name
        phoneName = $phone.name
        lastHandledStatus = ""
        createdAt = (Get-Date).ToString("o")
    }
}

function Invoke-LockWorkstation {
    param([switch]$Live)

    if ($Live) {
        Write-Host "Locking Windows workstation now..."
        & "$env:WINDIR\System32\rundll32.exe" user32.dll,LockWorkStation
        return
    }

    Write-Host "[dry-run] Windows lock requested. Re-run with -EnforceLock to actually lock this workstation."
}

function Send-Heartbeat {
    param([object]$Config)

    $device = Invoke-Json -Method Post -Uri "$($Config.baseUrl)/api/agent/devices/$($Config.laptopDeviceId)/heartbeat"
    Write-Host "Heartbeat OK: $($device.name) status=$($device.status)"

    if ($device.status -eq "TRUSTED" -and $Config.lastHandledStatus) {
        Update-AgentConfig -Config $Config -LastHandledStatus ""
    }

    if (($device.status -eq "LOCK_REQUESTED" -or $device.status -eq "REVOKED") -and $Config.lastHandledStatus -ne $device.status) {
        Invoke-LockWorkstation -Live:$EnforceLock
        Update-AgentConfig -Config $Config -LastHandledStatus $device.status
    }

    $device
}

function Invoke-PhoneLogin {
    param([object]$Config)

    Write-Host "Requesting phone approval for $($Config.employeeName)"
    $challenge = Invoke-Json -Method Post -Uri "$($Config.baseUrl)/api/agent/challenges" -Body @{
        employeeId = $Config.employeeId
        laptopDeviceId = $Config.laptopDeviceId
        phoneDeviceId = $Config.phoneDeviceId
    }

    Write-Host "Challenge $($challenge.id) is pending. Approve it in the dashboard, or use the demo mobile endpoint."

    $deadline = (Get-Date).AddMinutes(2)
    while ((Get-Date) -lt $deadline) {
        Start-Sleep -Seconds 2
        $current = Invoke-Json -Method Get -Uri "$($Config.baseUrl)/api/agent/challenges/$($challenge.id)"
        Write-Host "Challenge status: $($current.status)"

        if ($current.status -eq "APPROVED") {
            Write-Host "Login approved. A Credential Provider would now release the Windows logon."
            return $true
        }
        if ($current.status -eq "DENIED" -or $current.status -eq "EXPIRED") {
            Write-Host "Login blocked: $($current.status)"
            return $false
        }
    }

    Write-Host "Login blocked: timed out waiting for phone approval."
    $false
}

if ($Setup) {
    $config = New-AgentConfig
    Save-AgentConfig -Config $config
    Write-Host "Agent config saved to $ConfigPath"
    Write-Host "Employee: $($config.employeeName)"
    Write-Host "Laptop: $($config.laptopName)"
    Write-Host "Phone: $($config.phoneName)"
    exit 0
}

$config = Load-AgentConfig

if ($Login) {
    Invoke-PhoneLogin -Config $config | Out-Null
    exit 0
}

if ($Once) {
    Send-Heartbeat -Config $config | Out-Null
    exit 0
}

Write-Host "Windows agent started. Press Ctrl+C to stop."
Write-Host "Base URL: $($config.baseUrl)"
Write-Host "Laptop device: $($config.laptopDeviceId)"

while ($true) {
    try {
        Send-Heartbeat -Config $config | Out-Null
    } catch {
        Write-Warning $_.Exception.Message
    }
    Start-Sleep -Seconds $IntervalSeconds
}
