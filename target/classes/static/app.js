const state = {
    employees: [],
    devices: [],
    challenges: [],
    auditEvents: []
};

const $ = (selector) => document.querySelector(selector);

async function request(path, options = {}) {
    const response = await fetch(path, {
        headers: { "Content-Type": "application/json" },
        ...options
    });
    if (!response.ok) {
        const text = await response.text();
        throw new Error(text || response.statusText);
    }
    return response.json();
}

function toast(message) {
    const node = $("#toast");
    node.textContent = message;
    node.style.display = "flex";
    window.clearTimeout(toast.timer);
    toast.timer = window.setTimeout(() => node.style.display = "none", 2800);
}

function employeeName(id) {
    return state.employees.find(employee => employee.id === id)?.displayName || id;
}

function deviceName(id) {
    return state.devices.find(device => device.id === id)?.name || id;
}

function activeEmployees() {
    return state.employees.filter(employee => employee.status === "ACTIVE");
}

function trustedDevices(type, employeeId) {
    return state.devices.filter(device =>
        device.status === "TRUSTED" &&
        device.type === type &&
        (!employeeId || device.employeeId === employeeId)
    );
}

function option(value, label) {
    return `<option value="${value}">${label}</option>`;
}

function fillSelects() {
    const employeeOptions = activeEmployees()
        .map(employee => option(employee.id, `${employee.displayName} (${employee.email})`))
        .join("");

    document.querySelectorAll('select[name="employeeId"]').forEach(select => {
        select.innerHTML = employeeOptions || option("", "No active employees");
    });

    const challengeEmployeeId = $('#challenge-form select[name="employeeId"]').value;
    $('#challenge-form select[name="laptopDeviceId"]').innerHTML = trustedDevices("LAPTOP", challengeEmployeeId)
        .map(device => option(device.id, device.name))
        .join("") || option("", "No trusted laptops");
    $('#challenge-form select[name="phoneDeviceId"]').innerHTML = trustedDevices("PHONE", challengeEmployeeId)
        .map(device => option(device.id, device.name))
        .join("") || option("", "No trusted phones");
}

function renderSummary() {
    const active = state.employees.filter(employee => employee.status === "ACTIVE").length;
    const trusted = state.devices.filter(device => device.status === "TRUSTED").length;
    const pending = state.challenges.filter(challenge => challenge.status === "PENDING").length;
    const revoked = state.employees.filter(employee => employee.status === "REVOKED").length;
    $("#summary").innerHTML = [
        ["Active Employees", active],
        ["Trusted Devices", trusted],
        ["Pending Challenges", pending],
        ["Revoked Employees", revoked]
    ].map(([label, value]) => `<article class="metric"><span>${label}</span><strong>${value}</strong></article>`).join("");
}

function renderEmployees() {
    $("#employees").innerHTML = state.employees.map(employee => `
        <article class="item">
            <div class="item-head">
                <div>
                    <div class="item-title">${employee.displayName}</div>
                    <div class="item-meta">${employee.email}<br>${employee.id}</div>
                </div>
                <span class="pill ${employee.status}">${employee.status}</span>
            </div>
            <div class="item-actions">
                <button class="danger" data-action="revoke" data-id="${employee.id}" ${employee.status === "REVOKED" ? "disabled" : ""}>Revoke</button>
                <button class="secondary" data-action="reactivate" data-id="${employee.id}" ${employee.status === "ACTIVE" ? "disabled" : ""}>Reactivate</button>
            </div>
        </article>
    `).join("");
}

function renderDevices() {
    $("#devices").innerHTML = state.devices.map(device => `
        <article class="item">
            <div class="item-head">
                <div>
                    <div class="item-title">${device.name}</div>
                    <div class="item-meta">${device.type} for ${employeeName(device.employeeId)}<br>${device.id}</div>
                </div>
                <span class="pill ${device.status}">${device.status}</span>
            </div>
            <div class="item-actions">
                <button class="warn" data-action="lock" data-id="${device.id}" ${device.status === "REVOKED" ? "disabled" : ""}>Lock</button>
                <button class="secondary" data-action="trust" data-id="${device.id}" ${device.status === "TRUSTED" ? "disabled" : ""}>Trust</button>
                <button class="secondary" data-action="heartbeat" data-id="${device.id}">Heartbeat</button>
            </div>
        </article>
    `).join("");
}

function renderChallenges() {
    $("#challenges").innerHTML = state.challenges.map(challenge => `
        <article class="item">
            <div class="item-head">
                <div>
                    <div class="item-title">${employeeName(challenge.employeeId)}</div>
                    <div class="item-meta">
                        Laptop: ${deviceName(challenge.laptopDeviceId)}<br>
                        Phone: ${deviceName(challenge.phoneDeviceId)}<br>
                        ${challenge.id}
                    </div>
                </div>
                <span class="pill ${challenge.status}">${challenge.status}</span>
            </div>
            <div class="item-actions">
                <button data-action="approve" data-id="${challenge.id}" data-phone="${challenge.phoneDeviceId}" ${challenge.status !== "PENDING" ? "disabled" : ""}>Approve</button>
                <button class="danger" data-action="deny" data-id="${challenge.id}" data-phone="${challenge.phoneDeviceId}" ${challenge.status !== "PENDING" ? "disabled" : ""}>Deny</button>
            </div>
        </article>
    `).join("");
}

function renderAudit() {
    $("#audit").innerHTML = state.auditEvents.map(event => `
        <div class="audit-row">
            <span>${new Date(event.occurredAt).toLocaleString()}</span>
            <strong>${event.type}</strong>
            <span>${event.actor}</span>
        </div>
    `).join("");
}

function render() {
    fillSelects();
    renderSummary();
    renderEmployees();
    renderDevices();
    renderChallenges();
    renderAudit();
}

async function refresh() {
    Object.assign(state, await request("/api/admin/state"));
    render();
}

function formData(form) {
    return Object.fromEntries(new FormData(form).entries());
}

$("#refresh").addEventListener("click", () => refresh().then(() => toast("Refreshed")));

$("#employee-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    await request("/api/admin/employees", {
        method: "POST",
        body: JSON.stringify(formData(event.currentTarget))
    });
    event.currentTarget.reset();
    await refresh();
    toast("Employee created");
});

$("#device-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    await request("/api/admin/devices", {
        method: "POST",
        body: JSON.stringify(formData(event.currentTarget))
    });
    event.currentTarget.reset();
    await refresh();
    toast("Device enrolled");
});

$("#challenge-form select[name='employeeId']").addEventListener("change", fillSelects);

$("#challenge-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    await request("/api/agent/challenges", {
        method: "POST",
        body: JSON.stringify(formData(event.currentTarget))
    });
    await refresh();
    toast("Challenge requested");
});

document.body.addEventListener("click", async (event) => {
    const button = event.target.closest("button[data-action]");
    if (!button) {
        return;
    }
    const action = button.dataset.action;
    const id = button.dataset.id;
    if (action === "revoke") {
        await request(`/api/admin/employees/${id}/revoke`, { method: "POST" });
        toast("Employee revoked");
    }
    if (action === "reactivate") {
        await request(`/api/admin/employees/${id}/reactivate`, { method: "POST" });
        toast("Employee reactivated");
    }
    if (action === "lock") {
        await request(`/api/admin/devices/${id}/lock`, { method: "POST" });
        toast("Lock requested");
    }
    if (action === "trust") {
        await request(`/api/admin/devices/${id}/trust`, { method: "POST" });
        toast("Device trusted");
    }
    if (action === "heartbeat") {
        await request(`/api/agent/devices/${id}/heartbeat`, { method: "POST" });
        toast("Heartbeat received");
    }
    if (action === "approve" || action === "deny") {
        await request(`/api/mobile/challenges/${id}/decision`, {
            method: "POST",
            body: JSON.stringify({
                phoneDeviceId: button.dataset.phone,
                approved: action === "approve",
                signedNonce: "dashboard-demo-signature"
            })
        });
        toast(action === "approve" ? "Challenge approved" : "Challenge denied");
    }
    await refresh();
});

refresh().catch(error => toast(error.message));
