package com.company.securelogin.api;

import com.company.securelogin.model.AuditEvent;
import com.company.securelogin.model.Device;
import com.company.securelogin.model.Employee;
import com.company.securelogin.model.LoginChallenge;
import com.company.securelogin.service.SecureLoginService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final SecureLoginService service;

    public AdminController(SecureLoginService service) {
        this.service = service;
    }

    @GetMapping("/state")
    public Map<String, Object> state() {
        return Map.of(
                "employees", service.employees(),
                "devices", service.devices(),
                "challenges", service.challenges(),
                "auditEvents", service.auditEvents()
        );
    }

    @GetMapping("/employees")
    public List<Employee> employees() {
        return service.employees();
    }

    @PostMapping("/employees")
    public Employee createEmployee(@Valid @RequestBody Requests.CreateEmployeeRequest request) {
        return service.createEmployee(request);
    }

    @PostMapping("/employees/{employeeId}/revoke")
    public Employee revokeEmployee(@PathVariable String employeeId) {
        return service.revokeEmployee(employeeId);
    }

    @PostMapping("/employees/{employeeId}/reactivate")
    public Employee reactivateEmployee(@PathVariable String employeeId) {
        return service.reactivateEmployee(employeeId);
    }

    @GetMapping("/devices")
    public List<Device> devices() {
        return service.devices();
    }

    @PostMapping("/devices")
    public Device enrollDevice(@Valid @RequestBody Requests.EnrollDeviceRequest request) {
        return service.enrollDevice(request);
    }

    @PostMapping("/devices/{deviceId}/lock")
    public Device requestLock(@PathVariable String deviceId) {
        return service.requestLock(deviceId);
    }

    @PostMapping("/devices/{deviceId}/trust")
    public Device trustDevice(@PathVariable String deviceId) {
        return service.trustDevice(deviceId);
    }

    @GetMapping("/challenges")
    public List<LoginChallenge> challenges() {
        return service.challenges();
    }

    @GetMapping("/audit")
    public List<AuditEvent> auditEvents() {
        return service.auditEvents();
    }
}
