const USER_ROLE_LABELS = {
    ADMIN: 'Administrador',
    SUPERVISOR: 'Supervisor',
    OPERADOR: 'Operador',
    AUDITOR: 'Auditor'
};

const usersStatus = document.getElementById('usersStatus');
const usersTableBody = document.getElementById('usersTableBody');
const createUserSection = document.getElementById('createUserSection');
const createUserForm = document.getElementById('createUserForm');
const temporaryPasswordPanel = document.getElementById('temporaryPasswordPanel');
let temporaryPasswordValue = '';

function setUserFieldError(field, message) {
    const input = document.getElementById(field);
    const error = document.getElementById(`${field}Error`);
    if (input) input.setAttribute('aria-invalid', message ? 'true' : 'false');
    if (error) error.textContent = message || '';
}

function clearUserFieldErrors() {
    ['userName', 'userEmail', 'userRole'].forEach(field => setUserFieldError(field, ''));
}

function appendCell(row, value, label) {
    const cell = document.createElement('td');
    cell.dataset.label = label;
    cell.textContent = value;
    row.appendChild(cell);
}

function renderUsers(users) {
    usersTableBody.replaceChildren();
    users.forEach(user => {
        const row = document.createElement('tr');
        appendCell(row, user.nombre || '—', 'Nombre');
        appendCell(row, user.email || '—', 'Correo');
        appendCell(row, USER_ROLE_LABELS[user.rol] || user.rol || '—', 'Rol');
        const state = [
            user.activo ? 'Activo' : 'Inactivo',
            user.debeCambiarPassword ? 'Debe cambiar contraseña' : ''
        ].filter(Boolean).join(' · ');
        appendCell(row, state || '—', 'Estado');
        usersTableBody.appendChild(row);
    });
}

async function loadUsers() {
    usersStatus.textContent = 'Cargando usuarios…';
    usersTableBody.replaceChildren();
    const response = await ApiClient.request('/admin/users');
    if (response.status === 401) {
        window.location.replace('login.html');
        return;
    }
    if (response.status === 403) {
        window.location.replace('index.html');
        return;
    }
    if (!response.ok) throw new Error('No se pudo cargar el listado.');

    const payload = await response.json();
    const users = Array.isArray(payload) ? payload : [];
    renderUsers(users);
    if (users.length === 0) {
        usersStatus.textContent = 'No hay cuentas todavía. Usa «Crear usuario» para registrar la primera.';
    } else {
        usersStatus.textContent = `${users.length} ${users.length === 1 ? 'cuenta registrada' : 'cuentas registradas'}.`;
    }
}

function showLoadError() {
    usersStatus.replaceChildren(document.createTextNode('No se pudieron cargar las cuentas. Verifica la conexión y vuelve a intentar. '));
    const retry = document.createElement('button');
    retry.type = 'button';
    retry.className = 'users-secondary-button';
    retry.textContent = 'Reintentar';
    retry.addEventListener('click', () => loadUsers().catch(showLoadError));
    usersStatus.appendChild(retry);
}

function dismissTemporaryPassword() {
    temporaryPasswordValue = '';
    document.getElementById('temporaryPassword').textContent = '';
    document.getElementById('temporaryPasswordStatus').textContent = '';
    temporaryPasswordPanel.hidden = true;
}

document.getElementById('openCreateUser')?.addEventListener('click', () => {
    createUserSection.hidden = !createUserSection.hidden;
    document.getElementById('openCreateUser').setAttribute('aria-expanded', String(!createUserSection.hidden));
    if (!createUserSection.hidden) document.getElementById('userName').focus();
});

document.getElementById('cancelCreateUser')?.addEventListener('click', () => {
    createUserForm.reset();
    clearUserFieldErrors();
    document.getElementById('createUserError').textContent = '';
    createUserSection.hidden = true;
    document.getElementById('openCreateUser').setAttribute('aria-expanded', 'false');
    document.getElementById('openCreateUser').focus();
});

createUserForm?.addEventListener('submit', async event => {
    event.preventDefault();
    clearUserFieldErrors();
    document.getElementById('createUserError').textContent = '';
    if (!createUserForm.checkValidity()) {
        createUserForm.reportValidity();
        return;
    }

    const email = document.getElementById('userEmail');
    const name = document.getElementById('userName');
    const role = document.getElementById('userRole');
    const submit = document.getElementById('submitCreateUser');
    submit.disabled = true;
    submit.textContent = 'Creando…';

    try {
        const response = await ApiClient.request('/admin/users', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                email: email.value.trim(),
                nombre: name.value.trim(),
                rol: role.value
            })
        });
        if (!response.ok) {
            if (response.status === 409) {
                setUserFieldError('userEmail', 'Ya existe una cuenta con este correo.');
                email.focus();
            } else if (response.status === 400) {
                const errorPayload = await response.json().catch(() => ({}));
                const fieldMap = { email: 'userEmail', nombre: 'userName', rol: 'userRole' };
                const errors = Array.isArray(errorPayload.errors)
                    ? errorPayload.errors
                    : Object.entries(errorPayload.errors || errorPayload.fieldErrors || {}).map(([field, message]) => ({ field, message }));
                let firstInvalidField = null;
                errors.forEach(item => {
                    const inputId = fieldMap[item.field];
                    if (!inputId) return;
                    const message = String(item.defaultMessage || item.message || 'Revisa este campo.');
                    setUserFieldError(inputId, message);
                    firstInvalidField ||= inputId;
                });
                if (firstInvalidField) {
                    document.getElementById(firstInvalidField).focus();
                } else {
                    document.getElementById('createUserError').textContent = 'Revisa el correo, nombre y rol e inténtalo nuevamente.';
                }
            } else if (response.status === 403) {
                window.location.replace('index.html');
            } else {
                document.getElementById('createUserError').textContent = 'No se pudo crear la cuenta. Inténtalo nuevamente.';
            }
            return;
        }

        const result = await response.json();
        temporaryPasswordValue = result.passwordTemporal || '';
        document.getElementById('temporaryPassword').textContent = temporaryPasswordValue;
        temporaryPasswordPanel.hidden = !temporaryPasswordValue;
        if (temporaryPasswordValue) document.getElementById('temporaryPassword').focus();
        createUserForm.reset();
        createUserSection.hidden = true;
        document.getElementById('openCreateUser').setAttribute('aria-expanded', 'false');
        await loadUsers();
    } catch (error) {
        document.getElementById('createUserError').textContent = 'No se pudo conectar con el servidor. Inténtalo nuevamente.';
    } finally {
        submit.disabled = false;
        submit.textContent = 'Crear cuenta';
    }
});

document.getElementById('copyTemporaryPassword')?.addEventListener('click', async () => {
    const status = document.getElementById('temporaryPasswordStatus');
    if (!temporaryPasswordValue) return;
    try {
        if (navigator.clipboard && window.isSecureContext) {
            await navigator.clipboard.writeText(temporaryPasswordValue);
        } else {
            const field = document.createElement('textarea');
            field.value = temporaryPasswordValue;
            field.setAttribute('readonly', '');
            field.className = 'users-copy-fallback';
            document.body.appendChild(field);
            field.select();
            const copied = document.execCommand('copy');
            field.remove();
            if (!copied) throw new Error('Clipboard unavailable');
        }
        status.textContent = 'Contraseña copiada. Compártela por un canal seguro.';
    } catch (error) {
        status.textContent = 'No se pudo copiar automáticamente. Selecciona la contraseña y cópiala manualmente.';
        const range = document.createRange();
        range.selectNodeContents(document.getElementById('temporaryPassword'));
        const selection = window.getSelection();
        selection.removeAllRanges();
        selection.addRange(range);
    }
});

document.getElementById('dismissTemporaryPassword')?.addEventListener('click', () => {
    dismissTemporaryPassword();
    document.getElementById('openCreateUser').focus();
});
window.addEventListener('pagehide', dismissTemporaryPassword);

const pendingRequestsPath = '/admin/users/registration-requests';
const pendingRequestsList = document.getElementById('pendingRequestsList');
const pendingRequestsStatus = document.getElementById('pendingRequestsStatus');
const pendingRequestsFeedback = document.getElementById('pendingRequestsFeedback');
const pendingRequestsTitle = document.getElementById('pendingRequestsTitle');
const retryPendingRequests = document.getElementById('retryPendingRequests');
const rejectRegistrationDialog = document.getElementById('rejectRegistrationDialog');
const requestDateFormatter = new Intl.DateTimeFormat('es-PE', {
    dateStyle: 'medium',
    timeStyle: 'short'
});

function updatePendingRequestCount() {
    const count = pendingRequestsList.childElementCount;
    if (count === 0) {
        pendingRequestsStatus.textContent = 'No hay solicitudes pendientes.';
    } else {
        pendingRequestsStatus.textContent = count === 1 ? '1 solicitud pendiente.' : `${count} solicitudes pendientes.`;
    }
}

function removePendingRequest(row) {
    const restoreFocus = row.contains(document.activeElement) || document.activeElement === document.body;
    row.remove();
    updatePendingRequestCount();
    if (restoreFocus) pendingRequestsTitle.focus();
}

function createRequestButton(label, style, requesterName) {
    const button = document.createElement('button');
    button.type = 'button';
    button.className = style;
    button.textContent = label;
    button.setAttribute('aria-label', `${label} solicitud de ${requesterName}`);
    return button;
}

function confirmRegistrationRejection(requestName) {
    const message = document.getElementById('rejectRegistrationMessage');
    message.textContent = `Se eliminará la solicitud de ${requestName}. Podrá enviar una nueva desde la pantalla de acceso.`;
    rejectRegistrationDialog.returnValue = '';
    rejectRegistrationDialog.showModal();
    return new Promise(resolve => {
        rejectRegistrationDialog.addEventListener('close', () => {
            resolve(rejectRegistrationDialog.returnValue === 'reject');
        }, { once: true });
    });
}

function renderPendingRequest(request) {
    const { id, nombre, email, solicitadoEn } = request;
    const row = document.createElement('li');
    row.className = 'pending-request';

    const person = document.createElement('div');
    person.className = 'pending-request-person';
    const name = document.createElement('strong');
    name.textContent = nombre;
    const address = document.createElement('span');
    address.textContent = email;
    const submitted = new Date(solicitadoEn);
    person.append(name, address);
    if (solicitadoEn && Number.isFinite(submitted.getTime())) {
        const time = document.createElement('time');
        time.dateTime = solicitadoEn;
        time.textContent = requestDateFormatter.format(submitted);
        person.append(time);
    }

    const actions = document.createElement('div');
    actions.className = 'pending-request-actions';
    const roleLabel = document.createElement('label');
    roleLabel.textContent = 'Rol';
    const roleSelect = document.createElement('select');
    roleSelect.setAttribute('aria-label', `Rol para ${nombre}`);
    roleSelect.setAttribute('aria-describedby', 'pendingRequestsFeedback');
    roleSelect.required = true;
    roleSelect.append(new Option('Selecciona un rol', ''));
    for (const [role, label] of Object.entries(USER_ROLE_LABELS)) {
        roleSelect.append(new Option(label, role));
    }
    roleSelect.addEventListener('change', () => roleSelect.removeAttribute('aria-invalid'));
    roleLabel.append(roleSelect);

    const approve = createRequestButton('Aprobar', 'users-primary-button', nombre);
    const reject = createRequestButton('Rechazar', 'users-secondary-button', nombre);

    async function resolveRequest(action, selectedRole) {
        const trigger = action === 'approve' ? approve : reject;
        roleSelect.disabled = approve.disabled = reject.disabled = true;
        row.setAttribute('aria-busy', 'true');
        pendingRequestsFeedback.textContent = 'Guardando la decisión…';
        const options = { method: 'POST', signal: AbortSignal.timeout(15000) };
        if (action === 'approve') {
            options.headers = { 'Content-Type': 'application/json' };
            options.body = JSON.stringify({ rol: selectedRole });
        }

        try {
            const response = await ApiClient.request(`${pendingRequestsPath}/${encodeURIComponent(id)}/${action}`, options);
            if (response.ok) {
                removePendingRequest(row);
                pendingRequestsFeedback.textContent = action === 'approve' ? 'Cuenta aprobada.' : 'Solicitud rechazada.';
                if (action === 'approve') await loadUsers().catch(showLoadError);
            } else if (response.status === 404) {
                removePendingRequest(row);
                pendingRequestsFeedback.textContent = 'La solicitud ya fue resuelta. Actualiza la página para ver las cuentas.';
            } else if (response.status === 409) {
                pendingRequestsFeedback.textContent = 'Ya existe una cuenta con ese correo. Revisa la solicitud antes de resolverla.';
            } else if (response.status === 401) {
                window.location.replace('login.html');
            } else if (response.status === 403) {
                pendingRequestsFeedback.textContent = 'Vuelve a iniciar sesión para resolver solicitudes.';
            } else {
                pendingRequestsFeedback.textContent = 'No se pudo guardar la decisión. Inténtalo otra vez.';
            }
        } catch {
            pendingRequestsFeedback.textContent = 'No se pudo confirmar la decisión. Comprueba la conexión y vuelve a intentar.';
        } finally {
            row.removeAttribute('aria-busy');
            roleSelect.disabled = approve.disabled = reject.disabled = false;
            if (row.isConnected && document.activeElement === document.body) trigger.focus();
        }
    }

    approve.addEventListener('click', () => {
        if (!roleSelect.value) {
            roleSelect.setAttribute('aria-invalid', 'true');
            pendingRequestsFeedback.textContent = 'Selecciona un rol antes de aprobar.';
            roleSelect.focus();
            return;
        }
        resolveRequest('approve', roleSelect.value);
    });
    reject.addEventListener('click', async () => {
        if (await confirmRegistrationRejection(nombre)) resolveRequest('reject');
    });

    actions.append(roleLabel, approve, reject);
    row.append(person, actions);
    return row;
}

async function loadPendingRequests() {
    pendingRequestsStatus.textContent = 'Cargando solicitudes…';
    retryPendingRequests.hidden = true;
    try {
        const response = await ApiClient.request(pendingRequestsPath, { signal: AbortSignal.timeout(15000) });
        if (response.status === 401) {
            window.location.replace('login.html');
            return;
        }
        if (response.status === 403) {
            pendingRequestsStatus.textContent = 'El acceso a las solicitudes requiere una sesión de administrador.';
            return;
        }
        if (!response.ok) throw new Error('No se pudo cargar el listado.');
        const requests = await response.json();
        if (!Array.isArray(requests)) throw new Error('La respuesta no contiene la lista de solicitudes.');
        pendingRequestsList.replaceChildren(...requests.map(renderPendingRequest));
        updatePendingRequestCount();
    } catch {
        pendingRequestsStatus.textContent = 'No se pudieron cargar las solicitudes.';
        retryPendingRequests.hidden = false;
    }
}

retryPendingRequests.addEventListener('click', () => {
    pendingRequestsTitle.focus();
    loadPendingRequests();
});

async function initializeUsersPage() {
    try {
        await AuthRBAC.ready;
        const user = AuthRBAC.currentUser;
        if (!user || user.rol !== 'ADMIN') {
            window.location.replace('index.html');
            return;
        }
        AuthRBAC.aplicarPermisosEnUI(user);
        await Promise.all([loadUsers().catch(showLoadError), loadPendingRequests()]);
    } catch (error) {
        showLoadError();
    }
}

if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', () => initializeUsersPage().catch(showLoadError));
} else {
    initializeUsersPage().catch(showLoadError);
}
