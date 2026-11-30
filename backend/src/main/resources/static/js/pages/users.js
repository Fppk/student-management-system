(function () {
    const state = { page: 1, size: 10, total: 0, pages: 1 };
    const tbody = document.getElementById('usersTableBody');
    const card = document.getElementById('usersCard');
    const prompt = document.getElementById('usersAuthPrompt');

    async function load() {
        const token = localStorage.getItem('sms_token');
        if (!token) {
            card.style.display = 'none';
            prompt.style.display = 'block';
            return;
        }
        card.style.display = 'block';
        prompt.style.display = 'none';
        tbody.innerHTML = skeletonRows(5);

        try {
            const page = await apiGet(`/api/users?page=${state.page}&size=${state.size}`);
            state.total = Number(page.total || 0);
            state.pages = Math.max(1, Number(page.pages || 1));
            const records = page.records || [];
            if (!records.length) {
                tbody.innerHTML = `<tr><td colspan="5">${emptyState('暂无账号', '')}</td></tr>`;
                return;
            }
            tbody.innerHTML = records.map(u => `
                <tr>
                    <td class="mono">${u.id}</td>
                    <td><strong>${escapeHtml(u.username)}</strong></td>
                    <td><span class="badge ${u.role === 'ROLE_ADMIN' ? 'badge-blue' : u.role === 'ROLE_TEACHER' ? 'badge-green' : 'badge-amber'}">${escapeHtml(roleLabel(u.role))}</span></td>
                    <td class="mono">${u.studentId == null ? '-' : u.studentId}</td>
                    <td class="muted text-sm">${formatDateTime(u.createTime)}</td>
                </tr>
            `).join('');
            document.getElementById('usersPageInfo').textContent =
                `共 ${formatNumber(state.total)} 个账号 · 第 ${state.page} / ${state.pages} 页`;
            renderPager(document.getElementById('usersPager'), state.page, state.pages, pageNo => {
                state.page = pageNo;
                load();
            });
        } catch (error) {
            card.style.display = 'none';
            prompt.style.display = 'block';
            showToast(error.message || '请先登录', 'error');
        }
    }

    document.addEventListener('DOMContentLoaded', load);
})();
