(function () {
    const form = document.getElementById('loginForm');

    form.addEventListener('submit', async event => {
        event.preventDefault();
        if (!form.reportValidity()) return;

        const username = document.getElementById('loginUsername').value.trim();
        const password = document.getElementById('loginPassword').value;
        const btn = document.getElementById('loginSubmitBtn');

        setButtonLoading(btn, true, '登录中...');
        try {
            const data = await apiPost('/api/auth/login', { username, password });
            localStorage.setItem('sms_token', data.token);
            localStorage.setItem('sms_user', JSON.stringify(data));
            showToast(`欢迎回来，${data.username}`);
            const target = data.role === 'ROLE_STUDENT' ? '/my' : '/';
            setTimeout(() => { window.location.replace(target); }, 250);
        } catch (error) {
            showToast(error.message || '登录失败', 'error');
        } finally {
            setButtonLoading(btn, false);
        }
    });
})();
