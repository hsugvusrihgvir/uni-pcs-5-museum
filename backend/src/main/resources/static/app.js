const state = {
    accessToken: sessionStorage.getItem("accessToken"),
    refreshToken: sessionStorage.getItem("refreshToken"),
    user: null,
    page: 0,
    totalPages: 0,
    bookings: [],
    visitors: [],
    exhibitions: [],
    noteBookingId: null,
    notes: [],
    users: []
};

const byId = id => document.getElementById(id);

document.addEventListener("DOMContentLoaded", () => {
    bindEvents();
    if (state.accessToken) {
        startApplication().catch(logout);
    }
});

function bindEvents() {
    byId("login-form").addEventListener("submit", login);
    byId("logout-button").addEventListener("click", logout);
    document.querySelectorAll(".tab").forEach(button => button.addEventListener("click", () => openView(button.dataset.view)));
    byId("add-booking").addEventListener("click", () => openBookingDialog());
    byId("booking-form").addEventListener("submit", saveBooking);
    document.querySelectorAll("[data-close-dialog]").forEach(button => button.addEventListener("click", () => byId("booking-dialog").close()));
    document.querySelectorAll("[data-close-notes]").forEach(button => button.addEventListener("click", () => byId("notes-dialog").close()));
    byId("note-form").addEventListener("submit", addNote);
    byId("reset-filters").addEventListener("click", resetFilters);
    ["status-filter", "exhibition-filter", "paid-filter", "archive-filter", "sort-filter"].forEach(id =>
        byId(id).addEventListener("change", () => loadBookings(0)));
    let searchTimer;
    byId("search").addEventListener("input", () => {
        clearTimeout(searchTimer);
        searchTimer = setTimeout(() => loadBookings(0), 300);
    });
    byId("previous-page").addEventListener("click", () => loadBookings(state.page - 1));
    byId("next-page").addEventListener("click", () => loadBookings(state.page + 1));
    byId("select-all").addEventListener("change", event => {
        document.querySelectorAll(".booking-check").forEach(check => check.checked = event.target.checked);
    });
    byId("apply-bulk").addEventListener("click", applyBulk);
    byId("export-bookings").addEventListener("click", exportBookings);
    byId("preview-import").addEventListener("click", () => importCsv(false));
    byId("apply-import").addEventListener("click", () => importCsv(true));
    byId("refresh-analytics").addEventListener("click", loadAnalytics);
    byId("add-user").addEventListener("click", createUser);
    byId("audit-search").addEventListener("change", loadAudit);
}

async function api(path, options = {}, retry = true) {
    const headers = new Headers(options.headers || {});
    if (state.accessToken) headers.set("Authorization", `Bearer ${state.accessToken}`);
    if (options.body && !(options.body instanceof FormData)) headers.set("Content-Type", "application/json");
    const response = await fetch(path, {...options, headers});

    if (response.status === 401 && retry && state.refreshToken) {
        const refreshed = await refreshAccessToken();
        if (refreshed) return api(path, options, false);
    }
    if (!response.ok) {
        let message = `Ошибка ${response.status}`;
        try {
            const error = await response.json();
            message = error.message || message;
            if (error.fieldErrors && Object.keys(error.fieldErrors).length) {
                message += " " + Object.values(error.fieldErrors).join(" ");
            }
        } catch (_) {
            // Если сервер вернул не JSON, показываем HTTP-код.
        }
        throw new Error(message);
    }
    if (response.status === 204) return null;
    const contentType = response.headers.get("content-type") || "";
    return contentType.includes("application/json") ? response.json() : response.blob();
}

async function refreshAccessToken() {
    const response = await fetch("/api/auth/refresh", {
        method: "POST",
        headers: {"Content-Type": "application/json"},
        body: JSON.stringify({refreshToken: state.refreshToken})
    });
    if (!response.ok) return false;
    saveTokens(await response.json());
    return true;
}

async function login(event) {
    event.preventDefault();
    byId("login-error").textContent = "";
    try {
        const tokens = await api("/api/auth/login", {
            method: "POST",
            body: JSON.stringify({email: byId("login-email").value, password: byId("login-password").value})
        }, false);
        saveTokens(tokens);
        await startApplication(byId("login-password").value);
    } catch (error) {
        byId("login-error").textContent = error.message;
    }
}

function saveTokens(tokens) {
    state.accessToken = tokens.accessToken;
    state.refreshToken = tokens.refreshToken;
    sessionStorage.setItem("accessToken", state.accessToken);
    sessionStorage.setItem("refreshToken", state.refreshToken);
}

async function requestPasswordChange(knownPassword = null) {
    const currentPassword = knownPassword || prompt("Используется временный пароль. Введите его ещё раз:");
    if (!currentPassword) throw new Error("Необходимо заменить временный пароль.");
    const newPassword = prompt("Введите новый пароль длиной не менее 10 символов:");
    if (!newPassword) throw new Error("Необходимо заменить временный пароль.");
    await api("/api/auth/change-password", {
        method: "POST",
        body: JSON.stringify({currentPassword, newPassword})
    });
    toast("Пароль изменён.");
}

async function startApplication(knownPassword = null) {
    state.user = await api("/api/auth/me");
    if (state.user.passwordChangeRequired) {
        await requestPasswordChange(knownPassword);
        state.user = await api("/api/auth/me");
    }
    byId("login-view").classList.add("hidden");
    byId("app-view").classList.remove("hidden");
    byId("current-user").textContent = `${state.user.name} · ${state.user.roles.join(", ")}`;
    applyRoleVisibility();
    await loadReferences();
    await loadBookings(0);
}

async function logout() {
    if (state.refreshToken && state.accessToken) {
        try {
            await api("/api/auth/logout", {method: "POST", body: JSON.stringify({refreshToken: state.refreshToken})}, false);
        } catch (_) {
            // Локальный выход выполняется, даже если сервер недоступен.
        }
    }
    sessionStorage.clear();
    state.accessToken = null;
    state.refreshToken = null;
    state.user = null;
    byId("app-view").classList.add("hidden");
    byId("login-view").classList.remove("hidden");
}

function applyRoleVisibility() {
    const editor = state.user.roles.includes("EDITOR") || state.user.roles.includes("ADMIN");
    const admin = state.user.roles.includes("ADMIN");
    document.querySelectorAll(".editor-only").forEach(element => element.classList.toggle("hidden", !editor));
    document.querySelectorAll(".admin-only").forEach(element => element.classList.toggle("hidden", !admin));
}

async function loadReferences() {
    [state.visitors, state.exhibitions] = await Promise.all([
        api("/api/references/visitors"), api("/api/references/exhibitions")
    ]);
    fillSelect(byId("booking-visitor"), state.visitors, visitor => visitor.id, visitor => `${visitor.fullName} (${visitor.email})`);
    fillSelect(byId("booking-exhibition"), state.exhibitions.filter(item => item.active), item => item.id, item => item.title);
    const exhibitionFilter = byId("exhibition-filter");
    exhibitionFilter.innerHTML = '<option value="">Все выставки</option>';
    state.exhibitions.forEach(item => exhibitionFilter.insertAdjacentHTML("beforeend",
        `<option value="${item.id}">${escapeHtml(item.title)}</option>`));
}

function fillSelect(select, items, value, label) {
    select.innerHTML = items.map(item => `<option value="${value(item)}">${escapeHtml(label(item))}</option>`).join("");
}

function currentFilterParams() {
    const params = new URLSearchParams();
    const values = {
        search: byId("search").value.trim(),
        status: byId("status-filter").value,
        exhibitionId: byId("exhibition-filter").value,
        paid: byId("paid-filter").value,
        archived: byId("archive-filter").value
    };
    Object.entries(values).forEach(([key, value]) => { if (value !== "") params.set(key, value); });
    return params;
}

async function loadBookings(page = 0) {
    if (page < 0 || (state.totalPages && page >= state.totalPages)) return;
    const params = currentFilterParams();
    const [sort, direction] = byId("sort-filter").value.split(",");
    params.set("page", page);
    params.set("size", "20");
    params.set("sort", sort);
    params.set("direction", direction);
    try {
        const result = await api(`/api/bookings?${params}`);
        state.bookings = result.content;
        state.page = result.number;
        state.totalPages = result.totalPages;
        renderBookings();
    } catch (error) {
        toast(error.message, true);
    }
}

function renderBookings() {
    const editor = state.user.roles.includes("EDITOR") || state.user.roles.includes("ADMIN");
    byId("booking-rows").innerHTML = state.bookings.length ? state.bookings.map(booking => `
        <tr>
            <td><input class="booking-check" type="checkbox" value="${booking.id}"></td>
            <td>${escapeHtml(booking.code)}</td>
            <td>${escapeHtml(booking.visitorName)}</td>
            <td>${escapeHtml(booking.exhibitionTitle)}</td>
            <td>${booking.visitDate}</td>
            <td><span class="badge">${booking.status}</span></td>
            <td>${booking.price == null ? "—" : `${booking.price.toFixed(2)} ₽`}</td>
            <td>${booking.paid ? "Да" : "Нет"}</td>
            <td>${booking.priority}</td>
            <td><div class="row-actions">
                <button class="secondary" onclick="openNotes('${booking.id}')">Заметки</button>
                ${editor ? `<button class="secondary" onclick="editBooking('${booking.id}')">Изменить</button>
                <button class="danger" onclick="toggleArchive('${booking.id}', ${booking.archived})">${booking.archived ? "Вернуть" : "В архив"}</button>` : ""}
            </div></td>
        </tr>`).join("") : '<tr><td colspan="10" class="muted">Бронирования не найдены.</td></tr>';
    byId("page-info").textContent = state.totalPages ? `Страница ${state.page + 1} из ${state.totalPages}` : "Нет данных";
    byId("previous-page").disabled = state.page === 0;
    byId("next-page").disabled = state.page + 1 >= state.totalPages;
    byId("select-all").checked = false;
}

function openBookingDialog(booking = null) {
    byId("booking-form").reset();
    byId("booking-error").textContent = "";
    byId("booking-id").value = booking?.id || "";
    byId("booking-version").value = booking?.version ?? "";
    byId("booking-dialog-title").textContent = booking ? `Изменение ${booking.code}` : "Новое бронирование";
    if (booking) {
        byId("booking-visitor").value = booking.visitorId;
        byId("booking-exhibition").value = booking.exhibitionId;
        byId("booking-date").value = booking.visitDate;
        byId("booking-status").value = booking.status;
        byId("booking-price").value = booking.price ?? "";
        byId("booking-paid").checked = booking.paid;
        byId("booking-tags").value = booking.tags.join(", ");
    } else {
        byId("booking-date").value = new Date().toISOString().slice(0, 10);
        byId("booking-status").value = "CREATED";
    }
    byId("booking-dialog").showModal();
}

async function editBooking(id) {
    try { openBookingDialog(await api(`/api/bookings/${id}`)); }
    catch (error) { toast(error.message, true); }
}

async function saveBooking(event) {
    event.preventDefault();
    const id = byId("booking-id").value;
    const priceValue = byId("booking-price").value;
    const request = {
        visitorId: Number(byId("booking-visitor").value),
        exhibitionId: Number(byId("booking-exhibition").value),
        visitDate: byId("booking-date").value,
        status: byId("booking-status").value,
        price: priceValue ? Number(priceValue) : null,
        paid: byId("booking-paid").checked,
        tags: byId("booking-tags").value.split(",").map(item => item.trim()).filter(Boolean),
        version: id ? Number(byId("booking-version").value) : null
    };
    try {
        await api(id ? `/api/bookings/${id}` : "/api/bookings", {
            method: id ? "PUT" : "POST",
            body: JSON.stringify(request)
        });
        byId("booking-dialog").close();
        toast(id ? "Бронирование изменено." : "Бронирование создано.");
        await loadBookings(state.page);
    } catch (error) {
        byId("booking-error").textContent = error.message;
    }
}

async function toggleArchive(id, archived) {
    if (!confirm(archived ? "Восстановить бронирование из архива?" : "Переместить бронирование в архив?")) return;
    try {
        await api(archived ? `/api/bookings/${id}/restore` : `/api/bookings/${id}`, {method: archived ? "POST" : "DELETE"});
        toast(archived ? "Бронирование восстановлено." : "Бронирование архивировано.");
        await loadBookings(state.page);
    } catch (error) { toast(error.message, true); }
}

async function applyBulk() {
    const ids = [...document.querySelectorAll(".booking-check:checked")].map(check => check.value);
    const action = byId("bulk-action").value;
    const value = byId("bulk-value").value.trim();
    if (!ids.length || !action) return toast("Выберите записи и массовое действие.", true);
    const request = {ids, action, status: action === "CHANGE_STATUS" ? value.toUpperCase() : null,
        tag: action === "ADD_TAG" || action === "REMOVE_TAG" ? value : null};
    try {
        const result = await api("/api/bookings/bulk", {method: "POST", body: JSON.stringify(request)});
        toast(`Выполнено: ${result.successfulIds.length}, ошибок: ${result.errors.length}.`, result.errors.length > 0);
        await loadBookings(state.page);
    } catch (error) { toast(error.message, true); }
}

async function openNotes(id) {
    state.noteBookingId = id;
    byId("notes-dialog").showModal();
    await loadNotes();
}

async function loadNotes() {
    try {
        const notes = await api(`/api/bookings/${state.noteBookingId}/notes`);
        state.notes = notes;
        const editor = state.user.roles.includes("EDITOR") || state.user.roles.includes("ADMIN");
        byId("notes-list").innerHTML = notes.length ? notes.map(note => `
            <div class="list-row"><strong>${note.pinned ? "📌 " : ""}${escapeHtml(note.author)}</strong>
            <p>${escapeHtml(note.text)}</p><small class="muted">${formatDateTime(note.updatedAt)}</small>
            ${editor ? `<div class="row-actions"><button class="secondary" onclick="editNote(${note.id})">Изменить</button>
            <button class="danger" onclick="deleteNote(${note.id})">Удалить</button></div>` : ""}</div>`).join("")
            : '<p class="muted">Заметок пока нет.</p>';
    } catch (error) { toast(error.message, true); }
}

async function addNote(event) {
    event.preventDefault();
    try {
        await api(`/api/bookings/${state.noteBookingId}/notes`, {method: "POST", body: JSON.stringify({
            text: byId("note-text").value, pinned: byId("note-pinned").checked
        })});
        event.target.reset();
        await loadNotes();
    } catch (error) { toast(error.message, true); }
}

async function editNote(id) {
    const note = state.notes.find(item => item.id === id);
    if (!note) return;
    const text = prompt("Текст заметки:", note.text);
    if (!text) return;
    const pinned = confirm("Закрепить заметку?");
    try {
        await api(`/api/bookings/${state.noteBookingId}/notes/${id}`, {
            method: "PUT", body: JSON.stringify({text, pinned})
        });
        await loadNotes();
    } catch (error) { toast(error.message, true); }
}

async function deleteNote(id) {
    if (!confirm("Удалить заметку?")) return;
    try {
        await api(`/api/bookings/${state.noteBookingId}/notes/${id}`, {method: "DELETE"});
        await loadNotes();
    } catch (error) { toast(error.message, true); }
}

async function exportBookings() {
    try {
        const blob = await api(`/api/bookings/export?${currentFilterParams()}`);
        const url = URL.createObjectURL(blob);
        const link = document.createElement("a");
        link.href = url;
        link.download = "museum-bookings.csv";
        link.click();
        URL.revokeObjectURL(url);
    } catch (error) { toast(error.message, true); }
}

async function importCsv(apply) {
    const file = byId("csv-file").files[0];
    if (!file) return toast("Выберите CSV-файл.", true);
    const form = new FormData();
    form.append("file", file);
    try {
        const updateExisting = apply && byId("update-existing").checked;
        const result = await api(`/api/bookings/import/${apply ? "apply" : "preview"}?updateExisting=${updateExisting}`, {
            method: "POST", body: form
        });
        toast(`Корректных строк: ${result.validRows}, ошибок: ${result.invalidRows}. ${result.errors.join(" ")}`, result.invalidRows > 0);
        if (apply) await loadBookings(0);
    } catch (error) { toast(error.message, true); }
}

function resetFilters() {
    byId("search").value = "";
    byId("status-filter").value = "";
    byId("exhibition-filter").value = "";
    byId("paid-filter").value = "";
    byId("archive-filter").value = "false";
    byId("sort-filter").value = "visitDate,asc";
    loadBookings(0);
}

async function openView(view) {
    document.querySelectorAll(".tab").forEach(button => button.classList.toggle("active", button.dataset.view === view));
    document.querySelectorAll(".view-panel").forEach(panel => panel.classList.add("hidden"));
    byId(`${view}-view`).classList.remove("hidden");
    if (view === "analytics") await loadAnalytics();
    if (view === "admin") await Promise.all([loadUsers(), loadAudit()]);
}

async function loadAnalytics() {
    try {
        const data = await api("/api/analytics/summary");
        const cards = [
            ["Всего", data.total], ["Активных", data.active], ["В архиве", data.archived],
            ["Оплачено", data.paid], ["Средняя цена", `${data.averagePrice.toFixed(2)} ₽`]
        ];
        byId("analytics-cards").innerHTML = cards.map(([label, value]) =>
            `<div class="stat-card"><span>${label}</span><strong>${value}</strong></div>`).join("");
        renderBars("status-stats", data.byStatus);
        renderBars("exhibition-stats", data.byExhibition);
        renderBars("priority-stats", data.byPriority);
    } catch (error) { toast(error.message, true); }
}

function renderBars(containerId, values) {
    const max = Math.max(1, ...Object.values(values));
    byId(containerId).innerHTML = Object.entries(values).map(([label, value]) => `
        <div class="bar-row"><span>${escapeHtml(label)}</span>
        <div class="bar" style="width:${value / max * 100}%"></div><strong>${value}</strong></div>`).join("");
}

async function loadUsers() {
    try {
        const data = await api("/api/admin/users?size=100");
        state.users = data.content;
        byId("user-list").innerHTML = data.content.map(user => `
            <div class="list-row"><strong>${escapeHtml(user.name)}</strong>
            <div>${escapeHtml(user.email)} · ${user.roles.join(", ")} · ${user.active ? "активен" : "отключён"}</div>
            <div class="row-actions"><button class="secondary" onclick="editUser(${user.id})">Изменить</button>
            <button class="secondary" onclick="resetUserPassword(${user.id})">Сбросить пароль</button></div></div>`).join("");
    } catch (error) { toast(error.message, true); }
}

async function editUser(id) {
    const user = state.users.find(item => item.id === id);
    if (!user) return;
    const name = prompt("Имя пользователя:", user.name);
    const email = prompt("Email:", user.email);
    const rolesText = prompt("Роли через запятую: VIEWER, EDITOR, ADMIN", user.roles.join(", "));
    if (!name || !email || !rolesText) return;
    const active = confirm("Учётная запись активна?");
    try {
        await api(`/api/admin/users/${id}`, {method: "PUT", body: JSON.stringify({
            name, email, roles: rolesText.split(",").map(role => role.trim().toUpperCase()), active
        })});
        toast("Пользователь изменён.");
        await loadUsers();
    } catch (error) { toast(error.message, true); }
}

async function createUser() {
    const name = prompt("Имя пользователя:");
    const email = prompt("Email:");
    const temporaryPassword = prompt("Временный пароль (минимум 10 символов):");
    const rolesText = prompt("Роли через запятую: VIEWER, EDITOR, ADMIN", "VIEWER");
    if (!name || !email || !temporaryPassword || !rolesText) return;
    try {
        await api("/api/admin/users", {method: "POST", body: JSON.stringify({
            name, email, temporaryPassword, roles: rolesText.split(",").map(role => role.trim().toUpperCase())
        })});
        toast("Пользователь создан.");
        await loadUsers();
    } catch (error) { toast(error.message, true); }
}

async function resetUserPassword(id) {
    const temporaryPassword = prompt("Новый временный пароль (минимум 10 символов):");
    if (!temporaryPassword) return;
    try {
        await api(`/api/admin/users/${id}/reset-password`, {method: "POST", body: JSON.stringify({temporaryPassword})});
        toast("Временный пароль установлен.");
    } catch (error) { toast(error.message, true); }
}

async function loadAudit() {
    try {
        const search = encodeURIComponent(byId("audit-search").value.trim());
        const data = await api(`/api/admin/audit?size=50&search=${search}`);
        byId("audit-list").innerHTML = data.content.map(event => `
            <div class="list-row"><strong>${escapeHtml(event.eventType)}</strong> · ${escapeHtml(event.username || "system")}
            <div>${escapeHtml(event.description)}</div><small class="muted">${formatDateTime(event.createdAt)} · ${escapeHtml(event.correlationId || "—")}</small></div>`).join("");
    } catch (error) { toast(error.message, true); }
}

function toast(message, error = false) {
    const element = byId("toast");
    element.textContent = message;
    element.style.background = error ? "#8c4c4c" : "#31483b";
    element.classList.remove("hidden");
    clearTimeout(toast.timer);
    toast.timer = setTimeout(() => element.classList.add("hidden"), 5000);
}

function escapeHtml(value) {
    return String(value ?? "").replace(/[&<>'"]/g, character => ({
        "&": "&amp;", "<": "&lt;", ">": "&gt;", "'": "&#39;", '"': "&quot;"
    })[character]);
}

function formatDateTime(value) {
    return value ? new Date(value).toLocaleString("ru-RU") : "—";
}

window.editBooking = editBooking;
window.toggleArchive = toggleArchive;
window.openNotes = openNotes;
window.editNote = editNote;
window.deleteNote = deleteNote;
window.editUser = editUser;
window.resetUserPassword = resetUserPassword;
