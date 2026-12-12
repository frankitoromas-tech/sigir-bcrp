const passwordForm = document.getElementById('passwordForm');
const passwordStatus = document.getElementById('passwordStatus');

function setPasswordError(id, message) {
    const error = document.getElementById(`${id}Error`);
    const field = document.getElementById(id);
    if (error) error.textContent = message || '';
    if (field) field.setAttribute('aria-invalid', message ? 'true' : 'false');
}

passwordForm?.addEventListener('submit', async event => {
    event.preventDefault();
    passwordStatus.textContent = '';
    ['currentPassword', 'newPassword', 'confirmPassword'].forEach(id => setPasswordError(id, ''));

    const currentPassword = document.getElementById('currentPassword').value;
    const newPassword = document.getElementById('newPassword').value;
    const confirmPassword = document.getElementById('confirmPassword').value;

    if (!currentPassword) {
        setPasswordError('currentPassword', 'Ingresa tu contraseña actual.');
        document.getElementById('currentPassword').focus();
        return;
    }
    if (newPassword.length < 12) {
        setPasswordError('newPassword', 'La nueva contraseña debe tener al menos 12 caracteres.');
        document.getElementById('newPassword').focus();
        return;
    }
    if (newPassword !== confirmPassword) {
        setPasswordError('confirmPassword', 'Las contraseñas no coinciden.');
        document.getElementById('confirmPassword').focus();
        return;
    }

    const submit = document.getElementById('savePassword');
    submit.disabled = true;
    submit.textContent = 'Guardando…';
    try {
        const response = await ApiClient.request('/auth/password', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ currentPassword, newPassword })
        });
        if (!response.ok) {
            if (response.status === 401) {
                setPasswordError('currentPassword', 'La contraseña actual no es correcta.');
                document.getElementById('currentPassword').focus();
            } else if (response.status === 400) {
                passwordStatus.textContent = 'No se pudo cambiar la contraseña. Verifica la contraseña actual y que la nueva tenga al menos 12 caracteres.';
            } else {
                passwordStatus.textContent = 'No se pudo guardar la contraseña. Inténtalo nuevamente.';
            }
            return;
        }

        document.getElementById('currentPassword').value = '';
        document.getElementById('newPassword').value = '';
        document.getElementById('confirmPassword').value = '';
        const user = await AuthRBAC.loadCurrentUser();
        if (user.debeCambiarPassword) {
            passwordStatus.textContent = 'El servidor aún requiere un cambio de contraseña. Vuelve a intentarlo.';
            return;
        }
        passwordStatus.textContent = 'Contraseña actualizada. Abriendo el sistema…';
        window.setTimeout(() => window.location.replace('index.html'), 600);
    } catch (error) {
        passwordStatus.textContent = 'No se pudo conectar con el servidor. Inténtalo nuevamente.';
    } finally {
        submit.disabled = false;
        submit.textContent = 'Guardar contraseña';
    }
});
