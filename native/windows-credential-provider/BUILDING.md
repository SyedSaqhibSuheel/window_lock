# Building On a Real Windows Dev Machine

This shell does not have the native Windows compiler or SDK, so build this on a Windows machine with Visual Studio installed.

## Prerequisites

- Visual Studio 2022
- Desktop development with C++
- Windows 11 SDK

## Suggested Project Type

- Dynamic-link library (DLL)
- x64 target
- Unicode
- `/permissive-`

## Required SDK Headers/Libraries

Headers typically needed:

- `credentialprovider.h`
- `credentialproviderevents.h`
- `shlwapi.h`
- `strsafe.h`

Libraries commonly needed:

- `ole32.lib`
- `shlwapi.lib`
- `uuid.lib`

## Safe Test Flow

1. Build DLL in a VM.
2. Keep default Microsoft password provider enabled.
3. Snapshot VM.
4. Register provider.
5. Reboot/sign out.
6. Confirm tile appears.
7. Test unregister path.

## Registration Shape

You will need registry keys under:

```text
HKCR\CLSID\{CLSID_SecureLoginProvider}
HKLM\SOFTWARE\Microsoft\Windows\CurrentVersion\Authentication\Credential Providers\{CLSID_SecureLoginProvider}
```

Do not disable the built-in password provider during early tests.
