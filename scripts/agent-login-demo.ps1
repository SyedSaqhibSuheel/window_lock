param(
    [string]$BaseUrl = "http://localhost:8080"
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

$state = Invoke-Json -Method Get -Uri "$BaseUrl/api/admin/state"
$employee = $state.employees | Where-Object { $_.status -eq "ACTIVE" } | Select-Object -First 1
if ($null -eq $employee) {
    throw "No active employee found. Create one in the dashboard first."
}

$laptop = $state.devices | Where-Object { $_.employeeId -eq $employee.id -and $_.type -eq "LAPTOP" -and $_.status -eq "TRUSTED" } | Select-Object -First 1
$phone = $state.devices | Where-Object { $_.employeeId -eq $employee.id -and $_.type -eq "PHONE" -and $_.status -eq "TRUSTED" } | Select-Object -First 1
if ($null -eq $laptop -or $null -eq $phone) {
    throw "The selected employee needs one trusted laptop and one trusted phone."
}

Write-Host "Laptop heartbeat: $($laptop.name)"
Invoke-Json -Method Post -Uri "$BaseUrl/api/agent/devices/$($laptop.id)/heartbeat" | Out-Null

Write-Host "Creating login challenge for $($employee.displayName)"
$challenge = Invoke-Json -Method Post -Uri "$BaseUrl/api/agent/challenges" -Body @{
    employeeId = $employee.id
    laptopDeviceId = $laptop.id
    phoneDeviceId = $phone.id
}

Write-Host "Challenge: $($challenge.id)"
Write-Host "Nonce: $($challenge.nonce)"

Write-Host "Phone approving challenge"
$decision = Invoke-Json -Method Post -Uri "$BaseUrl/api/mobile/challenges/$($challenge.id)/decision" -Body @{
    phoneDeviceId = $phone.id
    approved = $true
    signedNonce = "demo-signature"
}

Write-Host "Decision: $($decision.status)"
