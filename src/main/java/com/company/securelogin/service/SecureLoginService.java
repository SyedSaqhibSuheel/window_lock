package com.company.securelogin.service;

import com.company.securelogin.api.Requests.CreateChallengeRequest;
import com.company.securelogin.api.Requests.CreateEmployeeRequest;
import com.company.securelogin.api.Requests.DecideChallengeRequest;
import com.company.securelogin.api.Requests.EnrollDeviceRequest;
import com.company.securelogin.model.AuditEvent;
import com.company.securelogin.model.ChallengeStatus;
import com.company.securelogin.model.Device;
import com.company.securelogin.model.DeviceStatus;
import com.company.securelogin.model.DeviceType;
import com.company.securelogin.model.Employee;
import com.company.securelogin.model.EmployeeStatus;
import com.company.securelogin.model.LoginChallenge;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class SecureLoginService {
    private static final Duration CHALLENGE_TTL = Duration.ofMinutes(2);

    private final SecureRandom random = new SecureRandom();
    private final Map<String, Employee> employees = new ConcurrentHashMap<>();
    private final Map<String, Device> devices = new ConcurrentHashMap<>();
    private final Map<String, LoginChallenge> challenges = new ConcurrentHashMap<>();
    private final List<AuditEvent> auditEvents = new ArrayList<>();

    public SecureLoginService() {
        seedDemoData();
    }

    public List<Employee> employees() {
        return employees.values().stream()
                .sorted(Comparator.comparing(Employee::createdAt))
                .toList();
    }

    public Employee createEmployee(CreateEmployeeRequest request) {
        Instant now = Instant.now();
        Employee employee = new Employee(id("emp"), request.email(), request.displayName(), EmployeeStatus.ACTIVE, now, null);
        employees.put(employee.id(), employee);
        audit("employee.created", "admin", Map.of("employeeId", employee.id(), "email", employee.email()));
        return employee;
    }

    public Employee revokeEmployee(String employeeId) {
        Employee employee = employee(employeeId);
        Employee revoked = employee.revoke(Instant.now());
        employees.put(employeeId, revoked);
        devices.values().stream()
                .filter(device -> device.employeeId().equals(employeeId))
                .forEach(device -> devices.put(device.id(), device.withStatus(DeviceStatus.REVOKED)));
        audit("employee.revoked", "admin", Map.of("employeeId", employeeId));
        return revoked;
    }

    public Employee reactivateEmployee(String employeeId) {
        Employee employee = employee(employeeId);
        Employee active = employee.reactivate();
        employees.put(employeeId, active);
        devices.values().stream()
                .filter(device -> device.employeeId().equals(employeeId))
                .forEach(device -> devices.put(device.id(), device.withStatus(DeviceStatus.TRUSTED)));
        audit("employee.reactivated", "admin", Map.of("employeeId", employeeId));
        return active;
    }

    public List<Device> devices() {
        return devices.values().stream()
                .sorted(Comparator.comparing(Device::enrolledAt))
                .toList();
    }

    public Device enrollDevice(EnrollDeviceRequest request) {
        Employee employee = employee(request.employeeId());
        requireActive(employee);
        Instant now = Instant.now();
        Device device = new Device(id("dev"), employee.id(), request.type(), request.name(), request.publicKey(), DeviceStatus.TRUSTED, now, now);
        devices.put(device.id(), device);
        audit("device.enrolled", "admin", Map.of("employeeId", employee.id(), "deviceId", device.id(), "type", device.type()));
        return device;
    }

    public Device heartbeat(String deviceId) {
        Device device = device(deviceId);
        Device updated = device.seen(Instant.now());
        devices.put(deviceId, updated);
        return updated;
    }

    public Device requestLock(String deviceId) {
        Device device = device(deviceId);
        Device locked = device.withStatus(DeviceStatus.LOCK_REQUESTED);
        devices.put(deviceId, locked);
        audit("device.lock_requested", "admin", Map.of("deviceId", deviceId));
        return locked;
    }

    public Device trustDevice(String deviceId) {
        Device device = device(deviceId);
        Employee employee = employee(device.employeeId());
        requireActive(employee);
        Device trusted = device.withStatus(DeviceStatus.TRUSTED);
        devices.put(deviceId, trusted);
        audit("device.trusted", "admin", Map.of("deviceId", deviceId));
        return trusted;
    }

    public LoginChallenge createChallenge(CreateChallengeRequest request) {
        Employee employee = employee(request.employeeId());
        requireActive(employee);

        Device laptop = device(request.laptopDeviceId());
        Device phone = device(request.phoneDeviceId());
        requireTrustedDevice(laptop, employee.id(), DeviceType.LAPTOP);
        requireTrustedDevice(phone, employee.id(), DeviceType.PHONE);

        Instant now = Instant.now();
        LoginChallenge challenge = new LoginChallenge(
                id("chal"),
                employee.id(),
                laptop.id(),
                phone.id(),
                nonce(),
                ChallengeStatus.PENDING,
                now,
                now.plus(CHALLENGE_TTL),
                null
        );
        challenges.put(challenge.id(), challenge);
        audit("login.challenge_created", laptop.id(), Map.of("challengeId", challenge.id(), "employeeId", employee.id()));
        return challenge;
    }

    public LoginChallenge decideChallenge(String challengeId, DecideChallengeRequest request) {
        LoginChallenge challenge = challenge(challengeId);
        if (challenge.status() != ChallengeStatus.PENDING) {
            throw new PolicyException("Challenge has already been decided.");
        }
        if (challenge.expiresAt().isBefore(Instant.now())) {
            LoginChallenge expired = challenge.withStatus(ChallengeStatus.EXPIRED, Instant.now());
            challenges.put(challengeId, expired);
            return expired;
        }
        if (!challenge.phoneDeviceId().equals(request.phoneDeviceId())) {
            throw new PolicyException("Challenge can only be decided by the enrolled phone device.");
        }

        ChallengeStatus status = request.approved() ? ChallengeStatus.APPROVED : ChallengeStatus.DENIED;
        LoginChallenge decided = challenge.withStatus(status, Instant.now());
        challenges.put(challengeId, decided);
        audit("login.challenge_" + status.name().toLowerCase(), request.phoneDeviceId(), Map.of("challengeId", challengeId));
        return decided;
    }

    public LoginChallenge challenge(String challengeId) {
        LoginChallenge challenge = challenges.compute(challengeId, (id, existing) -> {
            if (existing == null) {
                return null;
            }
            if (existing.status() == ChallengeStatus.PENDING && existing.expiresAt().isBefore(Instant.now())) {
                return existing.withStatus(ChallengeStatus.EXPIRED, Instant.now());
            }
            return existing;
        });
        if (challenge == null) {
            throw new NotFoundException("Challenge not found: " + challengeId);
        }
        return challenge;
    }

    public List<LoginChallenge> challenges() {
        return challenges.values().stream()
                .map(challenge -> challenge(challenge.id()))
                .sorted(Comparator.comparing(LoginChallenge::createdAt).reversed())
                .toList();
    }

    public List<AuditEvent> auditEvents() {
        synchronized (auditEvents) {
            return auditEvents.stream()
                    .sorted(Comparator.comparing(AuditEvent::occurredAt).reversed())
                    .toList();
        }
    }

    private Employee employee(String employeeId) {
        Employee employee = employees.get(employeeId);
        if (employee == null) {
            throw new NotFoundException("Employee not found: " + employeeId);
        }
        return employee;
    }

    private Device device(String deviceId) {
        Device device = devices.get(deviceId);
        if (device == null) {
            throw new NotFoundException("Device not found: " + deviceId);
        }
        return device;
    }

    private void requireActive(Employee employee) {
        if (employee.status() != EmployeeStatus.ACTIVE) {
            throw new PolicyException("Employee is revoked.");
        }
    }

    private void requireTrustedDevice(Device device, String employeeId, DeviceType type) {
        if (!device.employeeId().equals(employeeId) || device.type() != type || device.status() != DeviceStatus.TRUSTED) {
            throw new PolicyException("Device is not trusted for this employee and flow.");
        }
    }

    private String id(String prefix) {
        return prefix + "_" + UUID.randomUUID().toString().substring(0, 8);
    }

    private String nonce() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private void audit(String type, String actor, Map<String, Object> details) {
        synchronized (auditEvents) {
            auditEvents.add(new AuditEvent(id("evt"), Instant.now(), type, actor, details));
        }
    }

    private void seedDemoData() {
        Employee employee = createEmployee(new CreateEmployeeRequest("aisha@example.com", "Aisha Rao"));
        enrollDevice(new EnrollDeviceRequest(employee.id(), DeviceType.LAPTOP, "Aisha Windows Laptop", "demo-laptop-public-key"));
        enrollDevice(new EnrollDeviceRequest(employee.id(), DeviceType.PHONE, "Aisha Phone", "demo-phone-public-key"));
    }
}
