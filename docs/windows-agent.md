# Windows Agent Prototype

This is phase 2 of the secure login platform: a local laptop agent prototype.

The script in `scripts/windows-agent.ps1` represents the responsibilities that a later Rust/Go Windows service will take over:

- store enrolled employee/laptop/phone IDs
- heartbeat to the Java backend
- detect `LOCK_REQUESTED` or `REVOKED` device state
- optionally lock the Windows workstation
- request a phone-approval login challenge
- poll until the challenge is approved, denied, or expired

## Start the Backend

```powershell
cd d:\pin
java -jar target\secure-login-platform-0.1.0-SNAPSHOT.jar
```

Open:

```text
http://localhost:8080
```

## Configure the Agent

In another PowerShell window:

```powershell
cd d:\pin
.\scripts\windows-agent.ps1 -Setup
```

This creates:

```text
scripts\agent-config.json
```

The setup command picks the first active employee with one trusted laptop and one trusted phone. The seeded demo data already has this.

## Send One Heartbeat

```powershell
.\scripts\windows-agent.ps1 -Once
```

Expected result:

```text
Heartbeat OK: Aisha Windows Laptop status=TRUSTED
```

## Run the Agent Loop

```powershell
.\scripts\windows-agent.ps1
```

The agent sends a heartbeat every 10 seconds. In the dashboard, click `Lock` on the laptop device. The agent will detect the lock request.

The agent only reacts once per status transition. That means:

- `LOCK_REQUESTED` locks once
- `REVOKED` locks once
- returning the device to `TRUSTED` clears the handled state

By default the lock is a dry run. To actually lock Windows:

```powershell
.\scripts\windows-agent.ps1 -EnforceLock
```

## Test Phone Approval Login

```powershell
.\scripts\windows-agent.ps1 -Login
```

Then approve the pending challenge in the dashboard.

Expected result:

```text
Login approved. A Credential Provider would now release the Windows logon.
```

## What This Is Not Yet

This is not the final Windows Credential Provider. It is the agent side of the system, built first so the backend and policy behavior can be tested safely.

Next phase:

- create a Windows Credential Provider skeleton
- show company-branded logon tile
- call this agent/helper for phone approval
- keep the normal Windows password provider available as a recovery path
