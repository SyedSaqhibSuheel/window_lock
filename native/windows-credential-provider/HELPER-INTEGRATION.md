# Helper Integration Contract

This file defines the current contract between the native Credential Provider scaffold and the Windows login helper.

## Launch Shape

Prototype command:

```text
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "C:\SecureLogin\scripts\windows-login-helper.ps1" -Json
```

In the scaffold, this is launched from `SecureLoginCredential::GetSerialization`.

## Exit Code Contract

- `0` phone approved
- `1` helper/config/network error
- `2` phone denied
- `3` challenge expired
- `4` timeout

## Current Provider Behavior

- approved -> shows success text but does not serialize credentials yet
- denied/expired/timeout/error -> shows failure text in the tile

## Next Native Step

Replace the PowerShell helper with a native executable or service that can return:

- approval result
- user context
- unlock token or credential material for serialization

That is the last big gap before actual Windows phone-based sign-in.
