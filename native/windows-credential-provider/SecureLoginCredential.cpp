#include "SecureLoginCredential.h"

namespace {

HRESULT RunApprovalHelper(DWORD* exitCode) {
    if (!exitCode) {
        return E_INVALIDARG;
    }

    wchar_t commandLine[1024];
    HRESULT hr = StringCchPrintfW(
        commandLine,
        ARRAYSIZE(commandLine),
        L"\"%s\" %s",
        securelogin::kHelperPath,
        securelogin::kHelperArgs
    );
    if (FAILED(hr)) {
        return hr;
    }

    STARTUPINFOW startupInfo = {};
    startupInfo.cb = sizeof(startupInfo);

    PROCESS_INFORMATION processInfo = {};
    if (!CreateProcessW(
            nullptr,
            commandLine,
            nullptr,
            nullptr,
            FALSE,
            CREATE_NO_WINDOW,
            nullptr,
            nullptr,
            &startupInfo,
            &processInfo)) {
        return HRESULT_FROM_WIN32(GetLastError());
    }

    WaitForSingleObject(processInfo.hProcess, INFINITE);
    if (!GetExitCodeProcess(processInfo.hProcess, exitCode)) {
        hr = HRESULT_FROM_WIN32(GetLastError());
    } else {
        hr = S_OK;
    }

    CloseHandle(processInfo.hThread);
    CloseHandle(processInfo.hProcess);
    return hr;
}

HRESULT CopyStatusText(PCWSTR text, PWSTR* output) {
    if (!output) {
        return E_INVALIDARG;
    }
    return SHStrDupW(text, output);
}

}  // namespace

SecureLoginCredential::SecureLoginCredential()
    : _referenceCount(1),
      _events(nullptr) {
}

IFACEMETHODIMP SecureLoginCredential::QueryInterface(REFIID riid, void** ppv) {
    if (!ppv) {
        return E_INVALIDARG;
    }
    *ppv = nullptr;

    if (riid == IID_IUnknown || riid == IID_ICredentialProviderCredential) {
        *ppv = static_cast<ICredentialProviderCredential*>(this);
        AddRef();
        return S_OK;
    }
    return E_NOINTERFACE;
}

IFACEMETHODIMP_(ULONG) SecureLoginCredential::AddRef() {
    return static_cast<ULONG>(InterlockedIncrement(&_referenceCount));
}

IFACEMETHODIMP_(ULONG) SecureLoginCredential::Release() {
    const long count = InterlockedDecrement(&_referenceCount);
    if (count == 0) {
        delete this;
    }
    return static_cast<ULONG>(count);
}

IFACEMETHODIMP SecureLoginCredential::Advise(ICredentialProviderCredentialEvents* pcpce) {
    _events = pcpce;
    if (_events) {
        _events->AddRef();
    }
    return S_OK;
}

IFACEMETHODIMP SecureLoginCredential::UnAdvise() {
    if (_events) {
        _events->Release();
        _events = nullptr;
    }
    return S_OK;
}

IFACEMETHODIMP SecureLoginCredential::SetSelected(BOOL* pbAutoLogon) {
    if (!pbAutoLogon) {
        return E_INVALIDARG;
    }
    *pbAutoLogon = FALSE;
    return S_OK;
}

IFACEMETHODIMP SecureLoginCredential::SetDeselected() {
    return S_OK;
}

IFACEMETHODIMP SecureLoginCredential::GetFieldState(DWORD dwFieldID, CREDENTIAL_PROVIDER_FIELD_STATE* pcpfs, CREDENTIAL_PROVIDER_FIELD_INTERACTIVE_STATE* pcpfis) {
    if (!pcpfs || !pcpfis) {
        return E_INVALIDARG;
    }

    switch (dwFieldID) {
    case securelogin::FID_TILE_IMAGE:
    case securelogin::FID_LABEL:
    case securelogin::FID_SUBLABEL:
        *pcpfs = CPFS_DISPLAY_IN_SELECTED_TILE;
        *pcpfis = CPFIS_NONE;
        return S_OK;
    case securelogin::FID_SUBMIT:
        *pcpfs = CPFS_DISPLAY_IN_SELECTED_TILE;
        *pcpfis = CPFIS_FOCUSED;
        return S_OK;
    default:
        return E_INVALIDARG;
    }
}

IFACEMETHODIMP SecureLoginCredential::GetStringValue(DWORD dwFieldID, PWSTR* ppwsz) {
    if (!ppwsz) {
        return E_INVALIDARG;
    }

    switch (dwFieldID) {
    case securelogin::FID_LABEL:
        return SHStrDupW(securelogin::kTileLabel, ppwsz);
    case securelogin::FID_SUBLABEL:
        return SHStrDupW(securelogin::kTileSubLabel, ppwsz);
    default:
        return E_INVALIDARG;
    }
}

IFACEMETHODIMP SecureLoginCredential::GetBitmapValue(DWORD, HBITMAP*) {
    return E_NOTIMPL;
}

IFACEMETHODIMP SecureLoginCredential::GetCheckboxValue(DWORD, BOOL*, PWSTR*) {
    return E_NOTIMPL;
}

IFACEMETHODIMP SecureLoginCredential::GetSubmitButtonValue(DWORD dwFieldID, DWORD* pdwAdjacentTo) {
    if (dwFieldID != securelogin::FID_SUBMIT || !pdwAdjacentTo) {
        return E_INVALIDARG;
    }
    *pdwAdjacentTo = securelogin::FID_SUBLABEL;
    return S_OK;
}

IFACEMETHODIMP SecureLoginCredential::GetComboBoxValueCount(DWORD, DWORD*, DWORD*) {
    return E_NOTIMPL;
}

IFACEMETHODIMP SecureLoginCredential::GetComboBoxValueAt(DWORD, DWORD, PWSTR*) {
    return E_NOTIMPL;
}

IFACEMETHODIMP SecureLoginCredential::SetStringValue(DWORD, PCWSTR) {
    return E_NOTIMPL;
}

IFACEMETHODIMP SecureLoginCredential::SetCheckboxValue(DWORD, BOOL) {
    return E_NOTIMPL;
}

IFACEMETHODIMP SecureLoginCredential::SetComboBoxSelectedValue(DWORD, DWORD) {
    return E_NOTIMPL;
}

IFACEMETHODIMP SecureLoginCredential::CommandLinkClicked(DWORD) {
    return E_NOTIMPL;
}

IFACEMETHODIMP SecureLoginCredential::GetSerialization(
    CREDENTIAL_PROVIDER_GET_SERIALIZATION_RESPONSE* pcpgsr,
    CREDENTIAL_PROVIDER_CREDENTIAL_SERIALIZATION*,
    PWSTR* ppwszOptionalStatusText,
    CREDENTIAL_PROVIDER_STATUS_ICON* pcpsiOptionalStatusIcon) {
    if (!pcpgsr || !ppwszOptionalStatusText || !pcpsiOptionalStatusIcon) {
        return E_INVALIDARG;
    }

    DWORD helperExitCode = securelogin::kHelperErrorExitCode;
    const HRESULT hr = RunApprovalHelper(&helperExitCode);
    if (FAILED(hr)) {
        *pcpgsr = CPGSR_NO_CREDENTIAL_NOT_FINISHED;
        *pcpsiOptionalStatusIcon = CPSI_ERROR;
        return CopyStatusText(L"Could not launch the secure login helper.", ppwszOptionalStatusText);
    }

    switch (helperExitCode) {
    case securelogin::kHelperApprovedExitCode:
        // Next stage:
        // 1. obtain serialization material from the helper/service
        // 2. fill CREDENTIAL_PROVIDER_CREDENTIAL_SERIALIZATION
        // 3. return CPGSR_RETURN_CREDENTIAL_FINISHED
        *pcpgsr = CPGSR_NO_CREDENTIAL_NOT_FINISHED;
        *pcpsiOptionalStatusIcon = CPSI_SUCCESS;
        return CopyStatusText(L"Phone approval succeeded. Credential serialization is the next step.", ppwszOptionalStatusText);
    case securelogin::kHelperDeniedExitCode:
        *pcpgsr = CPGSR_NO_CREDENTIAL_NOT_FINISHED;
        *pcpsiOptionalStatusIcon = CPSI_ERROR;
        return CopyStatusText(L"Phone denied the sign-in request.", ppwszOptionalStatusText);
    case securelogin::kHelperExpiredExitCode:
        *pcpgsr = CPGSR_NO_CREDENTIAL_NOT_FINISHED;
        *pcpsiOptionalStatusIcon = CPSI_WARNING;
        return CopyStatusText(L"Phone approval expired.", ppwszOptionalStatusText);
    case securelogin::kHelperTimeoutExitCode:
        *pcpgsr = CPGSR_NO_CREDENTIAL_NOT_FINISHED;
        *pcpsiOptionalStatusIcon = CPSI_WARNING;
        return CopyStatusText(L"Timed out waiting for phone approval.", ppwszOptionalStatusText);
    default:
        *pcpgsr = CPGSR_NO_CREDENTIAL_NOT_FINISHED;
        *pcpsiOptionalStatusIcon = CPSI_ERROR;
        return CopyStatusText(L"Secure login helper returned an unexpected result.", ppwszOptionalStatusText);
    }
}

IFACEMETHODIMP SecureLoginCredential::ReportResult(NTSTATUS, NTSTATUS, PWSTR*, CREDENTIAL_PROVIDER_STATUS_ICON*) {
    return S_OK;
}
