(function () {
    const form = document.getElementById('loginForm');

    document.querySelectorAll('[data-demo-user]').forEach(btn => {
        btn.addEventListener('click', () => {
            document.getElementById('loginUsername').value = btn.dataset.demoUser;
            document.getElementById('loginPassword').value = btn.dataset.demoPass;
        });
    });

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
            showToast(`登录成功：${data.username}`);
            setTimeout(() => { window.location.href = '/users'; }, 350);
        } catch (error) {
            showToast(error.message || '登录失败', 'error');
        } finally {
            setButtonLoading(btn, false);
        }
    });
})();
