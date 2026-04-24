#include "SecureLoginProvider.h"

class SecureLoginClassFactory final : public IClassFactory {
public:
    SecureLoginClassFactory() : _referenceCount(1) {}

    IFACEMETHODIMP QueryInterface(REFIID riid, void** ppv) override {
        if (!ppv) {
            return E_INVALIDARG;
        }
        *ppv = nullptr;

        if (riid == IID_IUnknown || riid == IID_IClassFactory) {
            *ppv = static_cast<IClassFactory*>(this);
            AddRef();
            return S_OK;
        }
        return E_NOINTERFACE;
    }

    IFACEMETHODIMP_(ULONG) AddRef() override {
        return static_cast<ULONG>(InterlockedIncrement(&_referenceCount));
    }

    IFACEMETHODIMP_(ULONG) Release() override {
        const long count = InterlockedDecrement(&_referenceCount);
        if (count == 0) {
            delete this;
        }
        return static_cast<ULONG>(count);
    }

    IFACEMETHODIMP CreateInstance(IUnknown* pUnkOuter, REFIID riid, void** ppv) override {
        if (pUnkOuter) {
            return CLASS_E_NOAGGREGATION;
        }

        auto* provider = new SecureLoginProvider();
        const HRESULT hr = provider->QueryInterface(riid, ppv);
        provider->Release();
        return hr;
    }

    IFACEMETHODIMP LockServer(BOOL) override {
        return S_OK;
    }

private:
    ~SecureLoginClassFactory() = default;
    long _referenceCount;
};

HMODULE g_instance = nullptr;

BOOL APIENTRY DllMain(HMODULE hModule, DWORD ulReasonForCall, LPVOID) {
    if (ulReasonForCall == DLL_PROCESS_ATTACH) {
        g_instance = hModule;
        DisableThreadLibraryCalls(hModule);
    }
    return TRUE;
}

STDAPI DllCanUnloadNow() {
    return S_FALSE;
}

STDAPI DllGetClassObject(REFCLSID rclsid, REFIID riid, LPVOID* ppv) {
    if (rclsid != CLSID_SecureLoginProvider) {
        return CLASS_E_CLASSNOTAVAILABLE;
    }

    auto* factory = new SecureLoginClassFactory();
    const HRESULT hr = factory->QueryInterface(riid, ppv);
    factory->Release();
    return hr;
}

STDAPI DllRegisterServer() {
    // TODO: Write registration for:
    // HKCR\\CLSID\\{provider-clsid}
    // HKLM\\SOFTWARE\\Microsoft\\Windows\\CurrentVersion\\Authentication\\Credential Providers\\{provider-clsid}
    return E_NOTIMPL;
}

STDAPI DllUnregisterServer() {
    // TODO: Remove the registration keys above.
    return E_NOTIMPL;
}
