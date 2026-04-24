# Secure Login Platform MVP

This is a first working slice of an enterprise secure login platform:

- Admin control plane
- Employee and device enrollment
- Revocation/offboarding
- Laptop-agent login challenges
- Phone approval decisions
- Remote lock intent
- Audit trail

The current implementation uses in-memory storage so the flows are easy to run and inspect. The next production step is replacing the in-memory service with PostgreSQL-backed repositories, real cryptographic verification, and MDM-managed device deployment.

## Run

```powershell
mvn spring-boot:run
```

Then open:

```text
http://localhost:8080
```

## Agent/Phone Demo

With the server running:

```powershell
.\scripts\agent-login-demo.ps1
```

The script sends a laptop heartbeat, creates a login challenge, and approves it as the enrolled phone.

## Windows Agent Prototype

Configure the local agent:

```powershell
.\scripts\windows-agent.ps1 -Setup
```

Send one heartbeat:

```powershell
.\scripts\windows-agent.ps1 -Once
```

Run a phone-approval login request:

```powershell
.\scripts\windows-agent.ps1 -Login
```

Run the heartbeat loop:

```powershell
.\scripts\windows-agent.ps1
```

See [docs/windows-agent.md](docs/windows-agent.md) for the full flow, including dry-run versus real workstation lock behavior.

For repeat testing, the dashboard has `Reactivate` on revoked employees and `Trust` on locked/revoked devices.

## Windows Login Helper

This is the bridge the future Windows Credential Provider will call:

```powershell
.\scripts\windows-login-helper.ps1
```

Machine-readable mode:

```powershell
.\scripts\windows-login-helper.ps1 -Json
```

See [docs/windows-login-helper.md](docs/windows-login-helper.md).

## API Flow

1. Enroll an employee and their laptop/phone from the admin dashboard.
2. The laptop agent creates a challenge:

```http
POST /api/agent/challenges
{
  "employeeId": "emp_xxxxxxxx",
  "laptopDeviceId": "dev_laptop",
  "phoneDeviceId": "dev_phone"
}
```

3. The phone approves or denies:

```http
POST /api/mobile/challenges/{challengeId}/decision
{
  "phoneDeviceId": "dev_phone",
  "approved": true,
  "signedNonce": "placeholder-for-real-signature"
}
```

4. The laptop agent polls:

```http
GET /api/agent/challenges/{challengeId}
```

5. Admin revocation disables the employee and marks their devices revoked:

```http
POST /api/admin/employees/{employeeId}/revoke
```

## Security Notes

This MVP intentionally does not pretend to be production-secure yet. Before real deployment, add:

- WebAuthn/FIDO2 or hardware-backed challenge signatures
- PostgreSQL persistence
- mTLS/device certificates
- signed policy bundles
- admin authentication and RBAC
- secure agent update mechanism
- Windows Credential Provider integration
- MDM deployment and recovery policy
