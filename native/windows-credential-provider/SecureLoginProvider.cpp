#include "SecureLoginProvider.h"
#include "SecureLoginCredential.h"

SecureLoginProvider::SecureLoginProvider()
    : _referenceCount(1),
      _scenario(CPUS_INVALID),
      _events(nullptr),
      _adviseContext(0),
      _credential(nullptr) {
}

IFACEMETHODIMP SecureLoginProvider::QueryInterface(REFIID riid, void** ppv) {
    if (!ppv) {
        return E_INVALIDARG;
    }
    *ppv = nullptr;

    if (riid == IID_IUnknown || riid == IID_ICredentialProvider) {
        *ppv = static_cast<ICredentialProvider*>(this);
        AddRef();
        return S_OK;
    }
    return E_NOINTERFACE;
}

IFACEMETHODIMP_(ULONG) SecureLoginProvider::AddRef() {
    return static_cast<ULONG>(InterlockedIncrement(&_referenceCount));
}

IFACEMETHODIMP_(ULONG) SecureLoginProvider::Release() {
    const long count = InterlockedDecrement(&_referenceCount);
    if (count == 0) {
        delete this;
    }
    return static_cast<ULONG>(count);
}

IFACEMETHODIMP SecureLoginProvider::SetUsageScenario(CREDENTIAL_PROVIDER_USAGE_SCENARIO cpus, DWORD) {
    if (cpus != CPUS_LOGON && cpus != CPUS_UNLOCK_WORKSTATION) {
        return E_NOTIMPL;
    }
    _scenario = cpus;
    return S_OK;
}

IFACEMETHODIMP SecureLoginProvider::SetSerialization(const CREDENTIAL_PROVIDER_CREDENTIAL_SERIALIZATION*) {
    return E_NOTIMPL;
}

IFACEMETHODIMP SecureLoginProvider::Advise(ICredentialProviderEvents* pcpe, UINT_PTR upAdviseContext) {
    _events = pcpe;
    if (_events) {
        _events->AddRef();
    }
    _adviseContext = upAdviseContext;
    return S_OK;
}

IFACEMETHODIMP SecureLoginProvider::UnAdvise() {
    if (_events) {
        _events->Release();
        _events = nullptr;
    }
    _adviseContext = 0;
    return S_OK;
}

IFACEMETHODIMP SecureLoginProvider::GetFieldDescriptorCount(DWORD* pdwCount) {
    if (!pdwCount) {
        return E_INVALIDARG;
    }
    *pdwCount = securelogin::FID_NUM_FIELDS;
    return S_OK;
}

IFACEMETHODIMP SecureLoginProvider::GetFieldDescriptorAt(DWORD, CREDENTIAL_PROVIDER_FIELD_DESCRIPTOR**) {
    // TODO: Allocate and return descriptors for image, labels, and submit button.
    return E_NOTIMPL;
}

IFACEMETHODIMP SecureLoginProvider::GetCredentialCount(DWORD* pdwCount, DWORD* pdwDefault, BOOL* pbAutoLogonWithDefault) {
    if (!pdwCount || !pdwDefault || !pbAutoLogonWithDefault) {
        return E_INVALIDARG;
    }
    *pdwCount = 1;
    *pdwDefault = 0;
    *pbAutoLogonWithDefault = FALSE;
    return S_OK;
}

IFACEMETHODIMP SecureLoginProvider::GetCredentialAt(DWORD dwIndex, ICredentialProviderCredential** ppcpc) {
    if (!ppcpc) {
        return E_INVALIDARG;
    }
    *ppcpc = nullptr;

    if (dwIndex != 0) {
        return E_INVALIDARG;
    }

    if (!_credential) {
        _credential = new SecureLoginCredential();
    }

    return _credential->QueryInterface(IID_ICredentialProviderCredential, reinterpret_cast<void**>(ppcpc));
}
