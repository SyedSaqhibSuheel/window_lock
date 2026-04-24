param(
    [string]$ConfigPath = "$PSScriptRoot\agent-config.json",
    [int]$TimeoutSeconds = 120,
    [switch]$Json
)

$ErrorActionPreference = "Stop"

function Write-HelperResult {
    param(
        [string]$Status,
        [string]$Message,
        [string]$ChallengeId = "",
        [int]$ExitCode = 0
    )

    $result = [pscustomobject]@{
        status = $Status
        message = $Message
        challengeId = $ChallengeId
        timestamp = (Get-Date).ToString("o")
    }

    if ($Json) {
        $result | ConvertTo-Json -Depth 5
    } else {
        Write-Host "Status: $Status"
        if ($ChallengeId) {
            Write-Host "Challenge: $ChallengeId"
        }
        Write-Host $Message
    }

    exit $ExitCode
}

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

function Load-AgentConfig {
    if (-not (Test-Path $ConfigPath)) {
        throw "Agent config not found at $ConfigPath. Run .\scripts\windows-agent.ps1 -Setup first."
    }

    Get-Content -Path $ConfigPath -Raw | ConvertFrom-Json
}

try {
    $config = Load-AgentConfig

    $challenge = Invoke-Json -Method Post -Uri "$($config.baseUrl)/api/agent/challenges" -Body @{
        employeeId = $config.employeeId
        laptopDeviceId = $config.laptopDeviceId
        phoneDeviceId = $config.phoneDeviceId
    }

    if (-not $Json) {
        Write-Host "Waiting for phone approval for $($config.employeeName)..."
        Write-Host "Challenge: $($challenge.id)"
    }

    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        Start-Sleep -Seconds 2
        $current = Invoke-Json -Method Get -Uri "$($config.baseUrl)/api/agent/challenges/$($challenge.id)"

        if (-not $Json) {
            Write-Host "Challenge status: $($current.status)"
        }

        switch ($current.status) {
            "APPROVED" {
                Write-HelperResult -Status "approved" -Message "Phone approval complete. Provider can continue sign-in." -ChallengeId $challenge.id -ExitCode 0
            }
            "DENIED" {
                Write-HelperResult -Status "denied" -Message "Phone denied the sign-in request." -ChallengeId $challenge.id -ExitCode 2
            }
            "EXPIRED" {
                Write-HelperResult -Status "expired" -Message "Phone approval timed out." -ChallengeId $challenge.id -ExitCode 3
            }
        }
    }

    Write-HelperResult -Status "timeout" -Message "Timed out waiting for phone approval." -ChallengeId $challenge.id -ExitCode 4
} catch {
    Write-HelperResult -Status "error" -Message $_.Exception.Message -ExitCode 1
}
