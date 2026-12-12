function escapeHTML(value) {
    if (value === null || value === undefined) return '';
    return String(value)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');
}

function sanitizeHTML(value) {
    const raw = value === null || value === undefined ? '' : String(value);
    if (window.DOMPurify && typeof window.DOMPurify.sanitize === 'function') {
        return window.DOMPurify.sanitize(raw, {
            ADD_TAGS: ['svg', 'path', 'circle', 'line', 'polyline', 'rect', 'use', 'g', 'polygon', 'mark'],
            ADD_ATTR: [
                'viewBox', 'd', 'fill', 'stroke', 'stroke-width', 'stroke-linecap', 'stroke-linejoin',
                'cx', 'cy', 'r', 'x', 'y', 'x1', 'y1', 'x2', 'y2', 'points', 'width', 'height',
                'target', 'tabindex', 'role', 'aria-label', 'aria-modal', 'aria-expanded', 'aria-hidden',
                'data-action', 'data-ticket', 'data-incident-id', 'data-id', 'data-raw-json', 'data-entidad',
                'data-rol', 'data-target-state', 'data-step'
            ]
        });
    }
    return escapeHTML(raw);
}

window.escapeHTML = window.escapeHTML || escapeHTML;
window.sanitizeHTML = window.sanitizeHTML || sanitizeHTML;

const ROLES_BCRP = {
    ADMIN: {
        id: 'ADMIN',
        cargo: 'Administrador',
        nivelAcceso: 'Administración y operación',
        colorBadge: '#E2B357',
        permisos: {
            simularFalla: true,
            crearIncidente: true,
            mitigarIncidente: true,
            cerrarIncidente: true,
            generarSFT: true,
            exportarAuditoria: true,
            configuracionAvanzada: true
        }
    },
    SUPERVISOR: {
        id: 'SUPERVISOR',
        cargo: 'Supervisor',
        nivelAcceso: 'Operación completa',
        colorBadge: '#38BDF8',
        permisos: {
            simularFalla: false,
            crearIncidente: true,
            mitigarIncidente: true,
            cerrarIncidente: true,
            generarSFT: true,
            exportarAuditoria: true,
            configuracionAvanzada: true
        }
    },
    OPERADOR: {
        id: 'OPERADOR',
        cargo: 'Operador',
        nivelAcceso: 'Registro y mitigación de incidentes',
        colorBadge: '#38BDF8',
        permisos: {
            simularFalla: false,
            crearIncidente: true,
            mitigarIncidente: true,
            cerrarIncidente: false,
            generarSFT: true,
            exportarAuditoria: false,
            configuracionAvanzada: false
        }
    },
    AUDITOR: {
        id: 'AUDITOR',
        cargo: 'Auditor',
        nivelAcceso: 'Consulta y reportes',
        colorBadge: '#10B981',
        permisos: {
            simularFalla: false,
            crearIncidente: false,
            mitigarIncidente: false,
            cerrarIncidente: false,
            generarSFT: true,
            exportarAuditoria: true,
            configuracionAvanzada: false
        }
    }
};

const AuthRBAC = {
    currentUser: null,

    async loadCurrentUser() {
        const response = await ApiClient.request('/auth/me', { method: 'GET' });
        if (!response.ok) {
            const error = new Error('No hay una sesión activa.');
            error.status = response.status;
            throw error;
        }
        this.currentUser = await response.json();
        return this.currentUser;
    },

    async login(email, password) {
        const response = await ApiClient.request('/auth/login', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ email: String(email || '').trim(), password: String(password || '') })
        });
        if (!response.ok) {
            if (response.status === 401) {
                throw new Error('Credenciales incorrectas. Verifique su correo y contraseña.');
            }
            throw new Error('No se pudo iniciar sesión. Inténtelo nuevamente.');
        }
        this.currentUser = await response.json();
        return this.currentUser;
    },

    async logout() {
        try {
            await ApiClient.request('/auth/logout', { method: 'POST' });
        } finally {
            this.currentUser = null;
            window.location.assign('login.html');
        }
    },

    async requireSession(verifiedUser) {
        try {
            const user = verifiedUser || await this.loadCurrentUser();
            const path = window.location.pathname.toLowerCase();
            const isPasswordPage = path.endsWith('/cambiar-password.html') || path.endsWith('cambiar-password.html');
            const isUsersPage = path.endsWith('/usuarios.html') || path.endsWith('usuarios.html');

            if (user.debeCambiarPassword && !isPasswordPage) {
                window.location.replace('cambiar-password.html');
                return false;
            }
            if (!user.debeCambiarPassword && isPasswordPage) {
                window.location.replace('index.html');
                return false;
            }
            if (isUsersPage && user.rol !== 'ADMIN') {
                window.location.replace('index.html');
                return false;
            }
            this.aplicarPermisosEnUI(user);
            return true;
        } catch (error) {
            this.currentUser = null;
            window.location.replace('login.html');
            return false;
        }
    },

    obtenerRolActual() {
        const user = this.currentUser;
        const role = user && ROLES_BCRP[user.rol];
        if (!role) return null;
        const name = user.nombre || user.email;
        return {
            ...role,
            nombreCompleto: name,
            email: user.email,
            avatar: name.split(/\s+/).slice(0, 2).map(part => part.charAt(0)).join('').toUpperCase()
        };
    },

    aplicarPermisosEnUI(user = this.currentUser) {
        if (!user) return;
        const role = ROLES_BCRP[user.rol];
        if (!role) return;

        const name = user.nombre || user.email;
        const avatar = name.split(/\s+/).slice(0, 2).map(part => part.charAt(0)).join('').toUpperCase();
        const setText = (selector, value) => {
            const element = document.getElementById(selector);
            if (element) element.textContent = value || '';
        };

        setText('headerUserAvatar', avatar);
        setText('popoverUserAvatar', avatar);
        setText('headerUserName', name.split(/\s+/).slice(0, 2).join(' '));
        setText('popoverUserName', name);
        setText('popoverUserRole', role.cargo);
        setText('popoverUserEmail', user.email);

        const usersLink = document.getElementById('btnMenuUsuarios');
        if (usersLink) usersLink.hidden = user.rol !== 'ADMIN';
        document.querySelectorAll('.admin-users-nav').forEach(link => {
            link.hidden = user.rol !== 'ADMIN';
        });

        const setEnabled = (id, allowed) => {
            const control = document.getElementById(id);
            if (!control) return;
            control.disabled = !allowed;
            control.style.opacity = allowed ? '1' : '0.45';
            if (!allowed) control.setAttribute('title', 'Acción no disponible para su rol.');
            else control.removeAttribute('title');
        };
        setEnabled('btnSimularCaida', role.permisos.simularFalla);
        setEnabled('btnNuevoManual', role.permisos.crearIncidente);
        setEnabled('btnExportarBitacoraCsv', role.permisos.exportarAuditoria);

        const legacyName = document.querySelector('.user-info .user-name, .user-meta .user-name');
        const legacyRole = document.querySelector('.user-info .user-role, .user-meta .user-ad-domain');
        const legacyAvatar = document.querySelector('.user-avatar');
        if (legacyName) legacyName.textContent = name;
        if (legacyRole) legacyRole.textContent = role.cargo;
        if (legacyAvatar) legacyAvatar.textContent = avatar;
    },

    toggleMenuUsuario(event) {
        if (event) event.stopPropagation();
        const dropdown = document.getElementById('headerUserDropdown');
        const trigger = document.getElementById('btnUserMenuTrigger');
        const popover = document.getElementById('userMenuPopover');
        if (!dropdown) return;
        const isOpen = dropdown.classList.toggle('active');
        if (trigger) trigger.setAttribute('aria-expanded', String(isOpen));
        if (popover) popover.setAttribute('aria-hidden', String(!isOpen));
    },

    cerrarMenuUsuario(restoreFocus = false) {
        const dropdown = document.getElementById('headerUserDropdown');
        if (dropdown) dropdown.classList.remove('active');
        const trigger = document.getElementById('btnUserMenuTrigger');
        const popover = document.getElementById('userMenuPopover');
        if (trigger) trigger.setAttribute('aria-expanded', 'false');
        if (popover) popover.setAttribute('aria-hidden', 'true');
        if (restoreFocus && trigger) trigger.focus();
    },

    async inicializar() {
        const path = window.location.pathname.toLowerCase();
        const isLoginPage = path.endsWith('/login.html') || path.endsWith('login.html');

        if (!isLoginPage) document.body.style.visibility = 'hidden';
        try {
            const user = await this.loadCurrentUser();
            if (isLoginPage) {
                window.location.replace(user.debeCambiarPassword ? 'cambiar-password.html' : 'index.html');
                return;
            }
            if (!await this.requireSession(user)) return;
        } catch (error) {
            this.currentUser = null;
            if (!isLoginPage) {
                window.location.replace('login.html');
                return;
            }
        }

        if (isLoginPage) return;
        document.body.style.visibility = '';
        const trigger = document.getElementById('btnUserMenuTrigger');
        if (trigger) trigger.addEventListener('click', event => this.toggleMenuUsuario(event));
        document.addEventListener('click', event => {
            const dropdown = document.getElementById('headerUserDropdown');
            if (dropdown && !dropdown.contains(event.target)) this.cerrarMenuUsuario();
        });
        document.addEventListener('keydown', event => {
            if (event.key === 'Escape') this.cerrarMenuUsuario(true);
        });
    }
};

window.AuthRBAC = AuthRBAC;

const currentPath = window.location.pathname.toLowerCase();
if (!currentPath.endsWith('login.html') && document.body) {
    document.body.style.visibility = 'hidden';
}

AuthRBAC.ready = document.readyState === 'loading'
    ? new Promise(resolve => document.addEventListener('DOMContentLoaded', () => resolve(AuthRBAC.inicializar()), { once: true }))
    : AuthRBAC.inicializar();
