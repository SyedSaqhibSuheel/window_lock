#pragma once

#define WIN32_LEAN_AND_MEAN
#include <windows.h>
#include <credentialprovider.h>
#include <shlwapi.h>
#include <strsafe.h>

namespace securelogin {

constexpr wchar_t kProviderName[] = L"Secure Login Provider";
constexpr wchar_t kTileLabel[] = L"Approve from Phone";
constexpr wchar_t kTileSubLabel[] = L"Use your company identity and phone approval.";
constexpr wchar_t kHelperPath[] = LR"(C:\Windows\System32\WindowsPowerShell\v1.0\powershell.exe)";
constexpr wchar_t kHelperArgs[] = LR"(-NoProfile -ExecutionPolicy Bypass -File "C:\SecureLogin\scripts\windows-login-helper.ps1" -Json)";

constexpr DWORD kHelperApprovedExitCode = 0;
constexpr DWORD kHelperErrorExitCode = 1;
constexpr DWORD kHelperDeniedExitCode = 2;
constexpr DWORD kHelperExpiredExitCode = 3;
constexpr DWORD kHelperTimeoutExitCode = 4;

enum FieldId {
    FID_TILE_IMAGE = 0,
    FID_LABEL = 1,
    FID_SUBLABEL = 2,
    FID_SUBMIT = 3,
    FID_NUM_FIELDS = 4
};

}  // namespace securelogin
