(function () {
    const API_ROOT = '/api/v1';
    const CSRF_PATH = `${API_ROOT}/auth/csrf`;
    let csrfToken = null;
    let csrfHeaderName = 'X-CSRF-TOKEN';
    let csrfRequest = null;

    function apiPath(path) {
        if (typeof path !== 'string' || !path.startsWith('/')) {
            throw new TypeError('ApiClient requiere una ruta local que comience con /.');
        }
        const url = new URL(path, window.location.origin);
        if (url.origin !== window.location.origin) {
            throw new TypeError('ApiClient solo admite solicitudes al mismo origen.');
        }
        if (url.pathname === API_ROOT || url.pathname.startsWith(`${API_ROOT}/`)) {
            return `${url.pathname}${url.search}${url.hash}`;
        }
        return `${API_ROOT}${url.pathname}${url.search}${url.hash}`;
    }

    async function fetchCsrfToken(signal, forceRefresh = false) {
        if (forceRefresh) {
            csrfToken = null;
            csrfRequest = null;
        }
        if (csrfToken) return { token: csrfToken, headerName: csrfHeaderName };
        if (!csrfRequest) {
            csrfRequest = fetch(CSRF_PATH, {
                method: 'GET',
                credentials: 'same-origin',
                cache: 'no-store',
                headers: { Accept: 'application/json' },
                signal
            }).then(async response => {
                if (!response.ok) throw new Error('No se pudo preparar la protección CSRF.');
                const payload = await response.json();
                if (!payload || typeof payload.token !== 'string' || !payload.token) {
                    throw new Error('El servidor no entregó un token CSRF válido.');
                }
                csrfToken = payload.token;
                if (typeof payload.headerName === 'string' && /^[A-Za-z0-9-]+$/.test(payload.headerName)) {
                    csrfHeaderName = payload.headerName;
                }
                return { token: csrfToken, headerName: csrfHeaderName };
            }).finally(() => {
                csrfRequest = null;
            });
        }
        return csrfRequest;
    }

    window.ApiClient = {
        async refreshCsrfToken() {
            return fetchCsrfToken(undefined, true);
        },

        async request(path, options = {}) {
            const url = apiPath(path);
            const method = String(options.method || 'GET').toUpperCase();
            const headers = new Headers(options.headers || {});
            headers.set('Accept', headers.get('Accept') || 'application/json');

            if (!['GET', 'HEAD', 'OPTIONS'].includes(method)) {
                const csrf = await fetchCsrfToken(options.signal);
                headers.set(csrf.headerName, csrf.token);
            }

            const response = await fetch(url, {
                ...options,
                method,
                headers,
                credentials: 'same-origin'
            });

            if (method === 'POST' && url.split('?')[0] === `${API_ROOT}/auth/login` && response.ok) {
                csrfToken = null;
                csrfRequest = null;
            } else if (response.status === 403) {
                csrfToken = null;
                csrfRequest = null;
            }
            return response;
        }
    };
})();
