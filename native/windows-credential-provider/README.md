# Windows Credential Provider Skeleton

This folder contains a source skeleton for the next stage of the secure login platform: a custom Windows Credential Provider.

Current purpose:

- define the COM entry points and provider class layout
- expose one branded credential tile
- document where phone-approval login will plug in
- keep recovery and rollback front-and-center

This is intentionally a scaffold, not a production-ready provider.

## What This Will Eventually Do

At the Windows sign-in screen:

- show a company-branded tile
- display `Approve from Phone`
- launch a local helper process or service call
- helper talks to the existing backend/agent
- user approves challenge from phone
- provider serializes credentials for Windows logon flow

## What It Does Not Yet Do

- build in this shell
- register itself automatically
- replace the default Windows password provider
- serialize real credentials
- talk to LSASS or unlock the session end-to-end

## Why This Stage Matters

Credential Providers are easy to brick if rushed. The safe order is:

1. control plane
2. agent
3. helper/service bridge
4. provider tile
5. test on disposable VM
6. only then consider broader rollout

## Files

- `SecureLoginProvider.idl`: COM contracts for class/object ids
- `dllmain.cpp`: DLL entry points and class factory export stubs
- `SecureLoginProvider.h/.cpp`: provider object
- `SecureLoginCredential.h/.cpp`: credential tile object
- `guid.h`: provider and credential CLSIDs
- `common.h`: shared constants

## Build Notes

You need a proper Windows native toolchain, typically:

- Visual Studio with Desktop development with C++
- Windows SDK
- Credential Provider headers from the Windows SDK

Recommended first test target:

- Windows 11 VM snapshot
- separate local admin account
- default password provider left enabled

## Critical Safety Rules

- Never remove the Microsoft password provider during early tests.
- Always keep a recovery admin account.
- Test registration/unregistration only in a VM snapshot first.
- A bad provider can make the machine effectively unusable.

## Planned Integration Shape

Provider tile action:

```text
User clicks company sign-in tile
-> provider launches helper process
-> helper asks backend for login challenge
-> phone approves
-> helper exits 0 / non-zero
-> provider proceeds with serialization path
```

In this repo, the helper side maps to the work already built:

- Java backend
- Windows agent script prototype
- Windows login helper script
- phone approval challenge flow

Next step after this skeleton:

- wire the provider tile to the helper bridge
- then replace the helper script with a native executable or Windows service

## Current Helper Contract

The scaffold now assumes:

- helper path: `powershell.exe`
- helper script: `C:\SecureLogin\scripts\windows-login-helper.ps1`
- helper mode: `-Json`
- exit codes:
  - `0` approved
  - `1` helper error
  - `2` denied
  - `3` expired
  - `4` timeout

The provider currently maps those exit codes into user-visible status text. It does not yet create a real `CREDENTIAL_PROVIDER_CREDENTIAL_SERIALIZATION`.
