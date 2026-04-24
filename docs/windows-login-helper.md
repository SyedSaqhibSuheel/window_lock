# Windows Login Helper

This helper is the bridge between the future Credential Provider tile and the existing backend challenge flow.

File:

```text
scripts\windows-login-helper.ps1
```

## What It Does

- loads the enrolled laptop/phone config
- creates a backend login challenge
- waits for phone approval
- exits with a machine-friendly status code

## Why It Exists

The native Credential Provider should not contain all network logic directly in early prototypes. A helper bridge keeps the sign-in tile thinner and easier to debug.

## Run It

First make sure the agent config exists:

```powershell
cd d:\pin
.\scripts\windows-agent.ps1 -Setup
```

Then run the helper:

```powershell
.\scripts\windows-login-helper.ps1
```

Approve the request from:

- dashboard
- Android test app

## JSON Mode

For a native caller or automation:

```powershell
.\scripts\windows-login-helper.ps1 -Json
```

Example output:

```json
{
  "status": "approved",
  "message": "Phone approval complete. Provider can continue sign-in.",
  "challengeId": "chal_xxxxxxxx",
  "timestamp": "2026-04-23T13:00:00.0000000+05:30"
}
```

## Exit Codes

- `0` approved
- `1` helper/config/network error
- `2` denied
- `3` expired
- `4` timeout

## Planned Provider Integration

The future provider tile can invoke the helper like this:

```text
Credential Provider submit
-> launch helper
-> helper waits for approval
-> helper exits 0 / non-zero
-> provider maps that result to sign-in continuation or failure text
```

This is still a prototype bridge. It does not yet serialize Windows credentials.
