(function () {
    const loginView = document.getElementById('loginView');
    const registrationView = document.getElementById('registrationView');
    const openRegistration = document.getElementById('openRegistration');
    const closeRegistration = document.getElementById('closeRegistration');
    const form = document.getElementById('registrationForm');
    const submit = document.getElementById('submitRegistration');
    const summary = document.getElementById('registrationError');
    const status = document.getElementById('registrationStatus');
    const name = document.getElementById('registrationName');
    const email = document.getElementById('registrationEmail');
    const password = document.getElementById('registrationPassword');
    const confirmation = document.getElementById('registrationConfirmation');
    const fields = [name, email, password, confirmation];

    function setFieldError(field, message) {
        document.getElementById(`${field.id}Error`).textContent = message;
        field.setAttribute('aria-invalid', String(Boolean(message)));
    }

    function clearMessages() {
        summary.textContent = '';
        status.textContent = '';
        fields.forEach(field => setFieldError(field, ''));
    }

    function setRegistrationVisible(visible) {
        registrationView.hidden = !visible;
        loginView.hidden = visible;
        openRegistration.setAttribute('aria-expanded', String(visible));
        registrationView.closest('section').setAttribute(
            'aria-labelledby',
            visible ? 'registrationTitle' : 'login-title'
        );
        (visible ? name : openRegistration).focus();
    }

    openRegistration.addEventListener('click', () => {
        const previousEmail = document.getElementById('txtUsuario').value.trim();
        if (!email.value && previousEmail) email.value = previousEmail;
        setRegistrationVisible(true);
    });

    closeRegistration.addEventListener('click', () => {
        form.reset();
        clearMessages();
        form.hidden = false;
        setRegistrationVisible(false);
    });

    for (const field of fields) {
        field.addEventListener('input', () => {
            setFieldError(field, '');
            summary.textContent = '';
        });
    }

    form.addEventListener('submit', async event => {
        event.preventDefault();
        if (submit.disabled) return;
        clearMessages();

        const invalid = new Map();
        const nombre = name.value.trim();
        const correo = email.value.trim();
        const secret = password.value;
        if (!nombre) invalid.set(name, 'Escribe tu nombre.');
        if (!correo || email.validity.typeMismatch) invalid.set(email, 'Escribe un correo válido.');
        if (secret.length < 12) {
            invalid.set(password, 'Escribe al menos 12 caracteres.');
        } else if (new TextEncoder().encode(secret).length > 72) {
            invalid.set(password, 'La contraseña es demasiado larga. Usa menos caracteres.');
        }
        if (confirmation.value !== secret || !confirmation.value) {
            invalid.set(confirmation, 'Repite la misma contraseña.');
        }

        if (invalid.size) {
            invalid.forEach((message, field) => setFieldError(field, message));
            summary.textContent = 'Revisa los campos indicados.';
            invalid.keys().next().value.focus();
            return;
        }

        submit.disabled = true;
        closeRegistration.disabled = true;
        form.setAttribute('aria-busy', 'true');
        status.textContent = 'Enviando solicitud…';

        try {
            const response = await ApiClient.request('/auth/registration-requests', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ nombre, email: correo, password: secret }),
                signal: AbortSignal.timeout(15000)
            });
            status.textContent = '';
            if (response.status === 202) {
                form.reset();
                form.hidden = true;
                status.textContent = 'Solicitud recibida. El acceso queda pendiente de aprobación. Consulta con una persona administradora antes de iniciar sesión.';
                closeRegistration.disabled = false;
                closeRegistration.focus();
            } else if (response.status === 429) {
                summary.textContent = 'Llegaste al límite de solicitudes. Espera un momento y vuelve a intentar.';
            } else if (response.status === 400) {
                summary.textContent = 'Revisa el nombre, el correo y la contraseña e inténtalo otra vez.';
            } else {
                summary.textContent = 'No se pudo confirmar el envío. Inténtalo de nuevo.';
            }
        } catch {
            status.textContent = '';
            summary.textContent = 'No se pudo confirmar el envío. Comprueba tu conexión e inténtalo de nuevo.';
        } finally {
            submit.disabled = false;
            closeRegistration.disabled = false;
            form.removeAttribute('aria-busy');
            if (!form.hidden && document.activeElement === document.body) submit.focus();
        }
    });
})();
