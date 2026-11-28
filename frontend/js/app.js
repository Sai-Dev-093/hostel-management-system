
"use strict";

/* =========================================
   1. CONFIGURATION AND COMMON VARIABLES
========================================= */

const API_BASE_URL ="https://hostel-management-system-production-a63c9ecd.up.railway.app/api";

const $ = selector => document.querySelector(selector);

let token = localStorage.getItem("token");
let role = localStorage.getItem("role");
let username = localStorage.getItem("username");

let activeSection = null;

const ADMIN = "ADMIN";
const WARDEN = "WARDEN";
const STUDENT = "STUDENT";

const STAFF = [ADMIN, WARDEN];


/* =========================================
   2. MESSAGE HANDLING
========================================= */

function msg(message = "", type = "error") {

    const element = $("#msg");

    element.textContent = message;
    element.className = "message";

    if (message) {
        element.classList.add(type);
    }
}

function loginMessage(message = "") {
    $("#loginMsg").textContent = message;
}


/* =========================================
   3. LOGOUT
========================================= */

function logout(message = "") {

    localStorage.removeItem("token");
    localStorage.removeItem("role");
    localStorage.removeItem("username");

    token = null;
    role = null;
    username = null;

    activeSection = null;

    $("#app").hidden = true;
    $("#login").hidden = false;

    $("#loginForm").hidden = false;
    $("#registerForm").hidden = true;

    $("#showLogin").hidden = true;
    $("#showRegister").hidden = false;

    $("#loginText").textContent = "Don't have an account?";

    $("#content").replaceChildren();
    $("#nav").replaceChildren();

    loginMessage(message);
}


/* =========================================
   4. API REQUEST HANDLER
========================================= */

async function api(path, method = "GET", body = undefined) {

    const headers = {};

    if (body !== undefined) {
        headers["Content-Type"] = "application/json";
    }

    if (token) {
        headers["Authorization"] = "Bearer " + token;
    }

    let response;

    try {

        response = await fetch(API_BASE_URL + path, {
            method,
            headers,
            body: body !== undefined
                ? JSON.stringify(body)
                : undefined
        });

    } catch (error) {

        throw new Error(
            "Cannot connect to the server. Check your connection."
        );
    }

    if (response.status === 401 && token) {

        logout("Your session has expired. Please login again.");

        throw new Error("Session expired");
    }

    if (response.status === 204) {
        return null;
    }

    const contentType =
        response.headers.get("content-type") || "";

    let data = null;

    if (contentType.includes("application/json")) {

        data = await response.json().catch(() => null);

    } else {

        data = await response.text().catch(() => null);
    }

    if (!response.ok) {

        const errorMessage =
            data?.message ||
            data?.detail ||
            (typeof data === "string" ? data : null) ||
            "Request failed with status " + response.status;

        throw new Error(errorMessage);
    }

    return data;
}


/* =========================================
   5. LOGIN
========================================= */

$("#loginForm").addEventListener("submit", async event => {

    event.preventDefault();

    const button = $("#go");

    loginMessage("");

    button.disabled = true;
    button.textContent = "Logging in...";

    try {

        const data = await api(
            "/auth/login",
            "POST",
            {
                username: $("#u").value.trim(),
                password: $("#p").value
            }
        );

        if (!data?.token || !data?.role || !data?.username) {
            throw new Error("Invalid login response from server");
        }

        token = data.token;
        role = data.role;
        username = data.username;

        localStorage.setItem("token", token);
        localStorage.setItem("role", role);
        localStorage.setItem("username", username);

        $("#loginForm").reset();

        start();

    } catch (error) {

        loginMessage(error.message);

    } finally {

        button.disabled = false;
        button.textContent = "Login";
    }
});


/* =========================================
   6. SHOW REGISTRATION FORM
========================================= */

$("#showRegister").addEventListener("click", () => {

    $("#loginForm").hidden = true;
    $("#registerForm").hidden = false;

    $("#showRegister").hidden = true;
    $("#showLogin").hidden = false;

    $("#loginText").textContent = "Already have an account?";

    loginMessage("");
});


/* =========================================
   7. SHOW LOGIN FORM
========================================= */

$("#showLogin").addEventListener("click", () => {

    $("#registerForm").hidden = true;
    $("#loginForm").hidden = false;

    $("#showLogin").hidden = true;
    $("#showRegister").hidden = false;

    $("#loginText").textContent = "Don't have an account?";

    loginMessage("");
});


/* =========================================
   8. STUDENT REGISTRATION
========================================= */

$("#registerForm").addEventListener("submit", async event => {

    event.preventDefault();

    const button = $("#registerButton");

    loginMessage("");

    const student = {

        name: $("#regName").value.trim(),

        email: $("#regEmail").value.trim().toLowerCase(),

        phone: $("#regPhone").value.trim(),

        course: $("#regCourse").value.trim(),

        password: $("#regPassword").value
    };

    if (!student.name || !student.email || !student.password) {

        loginMessage("Please fill in all required fields.");

        return;
    }

    if (student.password.length < 6) {

        loginMessage("Password must contain at least 6 characters.");

        return;
    }

    button.disabled = true;
    button.textContent = "Creating Account...";

    try {

        const result = await api(
            "/auth/register",
            "POST",
            student
        );

        $("#registerForm").reset();

        // Fill email in the login form.
        $("#u").value = student.email;

        $("#registerForm").hidden = true;
        $("#loginForm").hidden = false;

        $("#showLogin").hidden = true;
        $("#showRegister").hidden = false;

        $("#loginText").textContent = "Don't have an account?";

        loginMessage(
            result?.message ||
            "Registration successful. Please login."
        );

    } catch (error) {

        loginMessage(error.message);

    } finally {

        button.disabled = false;
        button.textContent = "Create Account";
    }
});


/* =========================================
   9. TABLE CONFIGURATION
========================================= */

const TABLES = {

    Dashboard: {
        roles: STAFF,
        url: "/dashboard",
        type: "cards"
    },

    Students: {
        roles: STAFF,
        url: "/students?size=50",
        key: "content",

        columns: [
            ["id", "ID"],
            ["name", "Name"],
            ["email", "Email"],
            ["phone", "Phone"],
            ["course", "Course"],
            ["room.roomNumber", "Room"]
        ],

        form: [
            ["name", "text", "Name"],
            ["email", "email", "Email"],
            ["phone", "tel", "Phone"],
            ["course", "text", "Course"],
            ["password", "password", "Password"]
        ],

        post: "/students",

        actions: [

            {
                label: "Allocate",
                method: "POST",

                run: row => {

                    const roomId = prompt("Enter Room ID");

                    return roomId && roomId.trim()
                        ? `/rooms/${encodeURIComponent(roomId.trim())}/allocate/${row.id}`
                        : null;
                }
            },

            {
                label: "Vacate",
                method: "POST",

                run: row => `/rooms/vacate/${row.id}`
            },

            {
                label: "Deactivate",
                method: "DELETE",
                danger: true,

                run: row => {

                    if (!confirm(`Deactivate student ${row.name}?`)) {
                        return null;
                    }

                    return `/students/${row.id}`;
                }
            }
        ]
    },


    Rooms: {
        roles: STAFF,
        url: "/rooms",

        columns: [
            ["id", "ID"],
            ["roomNumber", "Room Number"],
            ["capacity", "Capacity"],
            ["occupied", "Occupied"],
            ["available", "Available Beds"]
        ],

        form: [
            ["roomNumber", "text", "Room Number"],
            ["capacity", "number", "Capacity"]
        ],

        post: "/rooms"
    },


    Complaints: {
        roles: STAFF,
        url: "/complaints",

        columns: [
            ["id", "ID"],
            ["student.name", "Student"],
            ["title", "Title"],
            ["description", "Description"],
            ["status", "Status"]
        ],

        actions: [

            {
                label: "Update Status",
                method: "PATCH",

                run: row => {

                    const status = prompt(
                        "Enter OPEN, IN_PROGRESS or RESOLVED"
                    );

                    if (!status) {
                        return null;
                    }

                    const value = status.trim().toUpperCase();

                    const allowed = [
                        "OPEN",
                        "IN_PROGRESS",
                        "RESOLVED"
                    ];

                    if (!allowed.includes(value)) {
                        throw new Error("Invalid complaint status");
                    }

                    return `/complaints/${row.id}/status?status=${encodeURIComponent(value)}`;
                }
            }
        ]
    },


    Payments: {
        roles: STAFF,
        url: "/payments",

        columns: [
            ["id", "ID"],
            ["student.name", "Student"],
            ["description", "Description"],
            ["amount", "Amount"],
            ["dueDate", "Due Date"],
            ["status", "Status"]
        ],

        form: [
            ["studentId", "number", "Student ID"],
            ["amount", "number", "Amount"],
            ["description", "text", "Description"],
            ["dueDate", "date", "Due Date"]
        ],

        post: "/payments",

        actions: [

            {
                label: "Mark Paid",
                method: "PATCH",

                run: row => {

                    if (!confirm("Mark this payment as paid?")) {
                        return null;
                    }

                    return `/payments/${row.id}/pay`;
                }
            }
        ]
    },


    Attendance: {
        roles: STAFF,
        url: "/attendance",

        columns: [
            ["student.name", "Student"],
            ["date", "Date"],
            ["present", "Present"]
        ],

        form: [
            ["studentId", "number", "Student ID"],
            ["date", "date", "Date"],
            ["present", "checkbox", "Present"]
        ],

        post: "/attendance"
    },


    Notices: {
        roles: [ADMIN, WARDEN, STUDENT],
        url: "/notices",

        columns: [
            ["title", "Title"],
            ["content", "Content"],
            ["postedBy", "Posted By"],
            ["postedAt", "Posted At"]
        ],

        form: [
            ["title", "text", "Title"],
            ["content", "textarea", "Content"]
        ],

        post: "/notices",
        formRoles: STAFF
    },


    Wardens: {
        roles: [ADMIN],

        form: [
            ["username", "text", "Username"],
            ["password", "password", "Password"]
        ],

        post: "/admin/wardens"
    },


    "My Info": {
        roles: [STUDENT],
        url: "/me",
        type: "cards"
    },


    "My Complaints": {
        roles: [STUDENT],
        url: "/me/complaints",

        columns: [
            ["id", "ID"],
            ["title", "Title"],
            ["description", "Description"],
            ["status", "Status"],
            ["createdAt", "Created At"]
        ],

        form: [
            ["title", "text", "Complaint Title"],
            ["description", "textarea", "Description"]
        ],

        post: "/complaints"
    },


    "My Payments": {
        roles: [STUDENT],
        url: "/me/payments",

        columns: [
            ["id", "ID"],
            ["description", "Description"],
            ["amount", "Amount"],
            ["dueDate", "Due Date"],
            ["status", "Status"]
        ]
    },


    "My Attendance": {
        roles: [STUDENT],
        url: "/me/attendance",

        columns: [
            ["date", "Date"],
            ["present", "Present"]
        ]
    }

};


/* =========================================
   10. READ OBJECT VALUES
========================================= */

function getValue(object, path) {

    return path
        .split(".")
        .reduce((value, key) => value?.[key], object);
}


/* =========================================
   11. CREATE FORMS
========================================= */

function createForm(section, config) {

    const form = document.createElement("form");

    form.className = "data-form";

    config.form.forEach(([name, type, labelText]) => {

        const wrapper = document.createElement("div");

        wrapper.className = "field";

        if (type === "checkbox") {

            wrapper.classList.add("checkbox-field");

            const input = document.createElement("input");

            input.type = "checkbox";
            input.name = name;
            input.id = section + "-" + name;

            const label = document.createElement("label");

            label.htmlFor = input.id;
            label.textContent = labelText;

            wrapper.append(input, label);

        } else {

            const label = document.createElement("label");

            label.textContent = labelText;
            label.htmlFor = section + "-" + name;

            let input;

            if (type === "textarea") {

                input = document.createElement("textarea");

            } else {

                input = document.createElement("input");

                input.type = type;

                if (type === "number") {
                    input.min = "0";
                    input.step = "any";
                }
            }

            input.name = name;
            input.id = section + "-" + name;
            input.required = true;

            wrapper.append(label, input);
        }

        form.append(wrapper);
    });


    const button = document.createElement("button");

    button.type = "submit";
    button.textContent = "Add";

    form.append(button);


    form.addEventListener("submit", async event => {

        event.preventDefault();

        const body = {};

        for (const [name, type] of config.form) {

            const input = form.elements[name];

            if (type === "checkbox") {

                body[name] = input.checked;

            } else if (type === "number") {

                body[name] = input.value === ""
                    ? null
                    : Number(input.value);

            } else {

                body[name] = input.value.trim();
            }
        }

        try {

            button.disabled = true;
            button.textContent = "Saving...";

            await api(config.post, "POST", body);

            form.reset();

            await show(section);

            msg("Record saved successfully", "success");

        } catch (error) {

            msg(error.message);

        } finally {

            button.disabled = false;
            button.textContent = "Add";
        }
    });

    return form;
}


/* =========================================
   12. CREATE TABLES
========================================= */

function createTable(config, rows, section) {

    const wrapper = document.createElement("div");

    wrapper.className = "table-wrapper";

    const table = document.createElement("table");

    const thead = document.createElement("thead");

    const headerRow = document.createElement("tr");

    config.columns.forEach(([, label]) => {

        const th = document.createElement("th");

        th.textContent = label;

        headerRow.append(th);
    });

    if (config.actions) {

        const th = document.createElement("th");

        th.textContent = "Actions";

        headerRow.append(th);
    }

    thead.append(headerRow);

    table.append(thead);


    const tbody = document.createElement("tbody");

    rows.forEach(row => {

        const tr = document.createElement("tr");

        config.columns.forEach(([key]) => {

            const td = document.createElement("td");

            let value;

            if (key === "available") {

                value = Number(row.capacity) - Number(row.occupied);

            } else {

                value = getValue(row, key);
            }

            if (value === null || value === undefined) {

                td.textContent = "—";

            } else if (typeof value === "boolean") {

                td.textContent = value ? "Yes" : "No";

            } else {

                td.textContent = String(value);
            }

            tr.append(td);
        });


        if (config.actions) {

            const td = document.createElement("td");

            config.actions.forEach(action => {

                const button = document.createElement("button");

                button.textContent = action.label;

                if (action.danger) {
                    button.classList.add("danger");
                }

                button.addEventListener("click", async () => {

                    try {

                        const path = action.run(row);

                        if (!path) return;

                        await api(path, action.method);

                        await show(section);

                        msg(
                            action.label + " completed successfully",
                            "success"
                        );

                    } catch (error) {

                        msg(error.message);
                    }
                });

                td.append(button);
            });

            tr.append(td);
        }

        tbody.append(tr);
    });

    table.append(tbody);

    wrapper.append(table);

    return wrapper;
}


/* =========================================
   13. EMPTY STATE
========================================= */

function emptyState(message) {

    const p = document.createElement("p");

    p.className = "empty-state";

    p.textContent = message;

    return p;
}


/* =========================================
   14. DASHBOARD CARDS
========================================= */

function createCards(data) {

    const container = document.createElement("div");

    container.className = "cards";

    Object.entries(data || {}).forEach(([key, value]) => {

        const card = document.createElement("div");

        card.className = "card";

        const heading = document.createElement("h2");

        const label = document.createElement("p");

        let displayValue = value;

        if (value && typeof value === "object") {

            displayValue =
                value.roomNumber ||
                value.name ||
                JSON.stringify(value);
        }

        if (typeof displayValue === "boolean") {
            displayValue = displayValue ? "Yes" : "No";
        }

        heading.textContent =
            displayValue === null || displayValue === undefined
                ? "—"
                : String(displayValue);

        label.textContent = key.replace(/([A-Z])/g, " $1");

        card.append(heading, label);

        container.append(card);
    });

    return container;
}


/* =========================================
   15. LOAD SECTIONS
========================================= */

async function show(section) {

    const config = TABLES[section];

    if (!config || !config.roles.includes(role)) {

        msg("You are not authorized to access this section");

        return;
    }

    activeSection = section;

    $("#title").textContent = section;

    msg("");

    const content = $("#content");

    content.replaceChildren();

    document.querySelectorAll("#nav button").forEach(button => {

        button.classList.toggle(
            "active",
            button.dataset.section === section
        );
    });

    const loading = emptyState("Loading...");

    content.append(loading);

    try {

        // Display the form if the user's role is allowed.
        if (config.form &&
            (!config.formRoles || config.formRoles.includes(role))) {

            content.append(createForm(section, config));
        }

        // Handle pages that only contain a form.
        // Example: Wardens.
        if (!config.url) {

            loading.remove();

            if (!config.form) {
                content.append(
                    emptyState("No content available.")
                );
            }

            return;
        }

        // Fetch data from the backend.
        const data = await api(config.url);

        loading.remove();

        // Display dashboard or profile cards.
        if (config.type === "cards") {

            if (!data || Object.keys(data).length === 0) {

                content.append(
                    emptyState("No information available.")
                );

            } else {

                content.append(createCards(data));
            }

            return;
        }

        // Extract records, including paginated responses.
        let rows = data;

        if (config.key) {
            rows = data?.[config.key];
        }

        // Display records.
        if (!Array.isArray(rows) || rows.length === 0) {

            content.append(
                emptyState("No records found.")
            );

        } else {

            content.append(
                createTable(config, rows, section)
            );
        }

    } catch (error) {

        content.replaceChildren(
            emptyState("Unable to load this section.")
        );

        msg(error.message);
    }
}

/* =========================================
   16. START APPLICATION
========================================= */

function start() {

    if (!token || !role ||
        ![ADMIN, WARDEN, STUDENT].includes(role)) {

        logout();

        return;
    }

    $("#login").hidden = true;

    $("#app").hidden = false;

    $("#usernameDisplay").textContent = username || "User";

    $("#roleDisplay").textContent = role;


    const nav = $("#nav");

    nav.replaceChildren();


    const sections = Object.keys(TABLES).filter(section =>
        TABLES[section].roles.includes(role)
    );


    sections.forEach(section => {

        const button = document.createElement("button");

        button.type = "button";

        button.textContent = section;

        button.dataset.section = section;


        button.onclick = () => {

            $("#sidebar").classList.remove("open");

            show(section);
        };


        nav.append(button);
    });


    const firstSection = sections[0];

    if (firstSection) {
        show(firstSection);
    }
}


/* =========================================
   17. LOGOUT BUTTON
========================================= */

$("#logout").addEventListener("click", () => {

    logout();
});


/* =========================================
   18. MOBILE SIDEBAR
========================================= */

$("#menuToggle").addEventListener("click", () => {

    $("#sidebar").classList.toggle("open");
});


/* =========================================
   19. INITIAL APPLICATION LOAD
========================================= */

if (token && role) {

    start();

} else {

    logout();
}
