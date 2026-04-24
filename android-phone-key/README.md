# Secure Login Phone Key Android App

This is a small Android Studio app for testing the current backend phone-approval flow.

What it does:

- connect to the Spring backend
- filter pending challenges for one enrolled phone device
- approve or deny login challenges

## Open In Android Studio

Open the folder:

```text
d:\pin\android-phone-key
```

Let Android Studio sync the Gradle project.
If Android Studio asks how to handle Gradle, choose the IDE-managed/default sync path and let it download the Android dependencies.

## Backend First

Run the backend on your PC:

```powershell
cd d:\pin
java -jar target\secure-login-platform-0.1.0-SNAPSHOT.jar
```

## Get the Phone Device ID

Use the dashboard at:

```text
http://localhost:8080
```

Copy the `id` of the phone device, for example:

```text
dev_xxxxxxxx
```

## Backend URL For Android

Use one of these:

- Android emulator: `http://10.0.2.2:8080`
- Physical Android phone on same Wi-Fi: `http://YOUR_PC_LAN_IP:8080`

Example:

```text
http://192.168.1.25:8080
```

If you use a physical phone, make sure Windows firewall allows inbound access to port `8080`.

## Test Flow

1. Start backend.
2. Open dashboard and create a login challenge from the laptop side.
3. Open Android app.
4. Enter backend URL.
5. Enter phone device id.
6. Tap `Save`.
7. Tap `Refresh`.
8. Tap `Approve` or `Deny`.

## Notes

- This prototype uses HTTP cleartext for local testing only.
- `signedNonce` is still a placeholder in this phase.
- The app currently reads challenge state through `/api/admin/state` for convenience.
