/**
 * 公共 UI 能力：toast、确认框、弹窗、抽屉、分页、加载态。
 */

function showToast(message, type = 'success') {
    let container = document.getElementById('toastContainer');
    if (!container) {
        container = document.createElement('div');
        container.id = 'toastContainer';
        container.className = 'toast-container';
        document.body.appendChild(container);
    }

    const toast = document.createElement('div');
    toast.className = `toast ${type}`;
    toast.innerHTML = `<span class="toast-mark">${type === 'error' ? '!' : '✓'}</span><span>${escapeHtml(message)}</span>`;
    container.appendChild(toast);

    setTimeout(() => {
        toast.style.opacity = '0';
        toast.style.transform = 'translateY(-6px)';
        toast.style.transition = '0.2s ease';
        setTimeout(() => toast.remove(), 220);
    }, 2800);
}

function confirmAction({ title = '确认操作', message = '确定要继续吗？', okText = '确认', danger = true } = {}) {
    const dialog = document.getElementById('confirmDialog');
    if (!dialog) {
        return Promise.resolve(window.confirm(message));
    }

    const titleEl = document.getElementById('confirmTitle');
    const messageEl = document.getElementById('confirmMessage');
    const okBtn = document.getElementById('confirmOk');
    const cancelBtn = document.getElementById('confirmCancel');
    const closeBtn = document.getElementById('confirmClose');

    titleEl.textContent = title;
    messageEl.textContent = message;
    okBtn.textContent = okText;
    okBtn.className = `btn ${danger ? 'btn-danger' : 'btn-primary'}`;

    return new Promise(resolve => {
        let settled = false;
        const finish = value => {
            if (settled) return;
            settled = true;
            dialog.close();
            resolve(value);
        };

        okBtn.onclick = () => finish(true);
        cancelBtn.onclick = () => finish(false);
        closeBtn.onclick = () => finish(false);
        dialog.oncancel = event => {
            event.preventDefault();
            finish(false);
        };

        dialog.showModal();
    });
}

function openDialog(id) {
    const dialog = document.getElementById(id);
    if (dialog) dialog.showModal();
}

function closeDialog(id) {
    const dialog = document.getElementById(id);
    if (dialog && dialog.open) dialog.close();
}

function openDrawer(id) {
    const drawer = document.getElementById(id);
    const backdrop = document.getElementById('drawerBackdrop');
    if (!drawer) return;
    drawer.classList.add('open');
    if (backdrop) backdrop.classList.add('open');
    document.body.style.overflow = 'hidden';
}

function closeDrawer() {
    document.querySelectorAll('.drawer.open').forEach(drawer => drawer.classList.remove('open'));
    const backdrop = document.getElementById('drawerBackdrop');
    if (backdrop) backdrop.classList.remove('open');
    document.body.style.overflow = '';
}

function setButtonLoading(button, loading, loadingText = '处理中...') {
    if (!button) return;
    if (loading) {
        button.dataset.originalText = button.textContent;
        button.disabled = true;
        button.textContent = loadingText;
    } else {
        button.disabled = false;
        button.textContent = button.dataset.originalText || button.textContent;
    }
}

function renderPager(container, current, total, onChange) {
    if (!container) return;
    const safeTotal = Math.max(1, Number(total) || 1);
    const safeCurrent = Math.min(Math.max(1, Number(current) || 1), safeTotal);
    const pages = [];
    const start = Math.max(1, safeCurrent - 2);
    const end = Math.min(safeTotal, safeCurrent + 2);

    if (start > 1) pages.push(1);
    if (start > 2) pages.push('...');
    for (let i = start; i <= end; i++) pages.push(i);
    if (end < safeTotal - 1) pages.push('...');
    if (end < safeTotal) pages.push(safeTotal);

    container.innerHTML = `
        <button class="page-btn" data-page="${safeCurrent - 1}" ${safeCurrent <= 1 ? 'disabled' : ''}>上一页</button>
        ${pages.map(p => p === '...'
            ? '<span class="page-btn" style="border:0;background:transparent;">…</span>'
            : `<button class="page-btn ${p === safeCurrent ? 'active' : ''}" data-page="${p}">${p}</button>`
        ).join('')}
        <button class="page-btn" data-page="${safeCurrent + 1}" ${safeCurrent >= safeTotal ? 'disabled' : ''}>下一页</button>
    `;

    container.querySelectorAll('button[data-page]').forEach(btn => {
        btn.addEventListener('click', () => {
            const page = Number(btn.dataset.page);
            if (page >= 1 && page <= safeTotal && page !== safeCurrent) {
                onChange(page);
            }
        });
    });
}

function emptyState(title = '暂无数据', text = '换个筛选条件试试') {
    return `
        <div class="empty-state">
            <div class="empty-icon">
                <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
                    <path d="M4 7.5A2.5 2.5 0 0 1 6.5 5h11A2.5 2.5 0 0 1 20 7.5v9a2.5 2.5 0 0 1-2.5 2.5h-11A2.5 2.5 0 0 1 4 16.5v-9Z"/>
                    <path d="M4 9h16M9 5v4"/>
                </svg>
            </div>
            <strong>${escapeHtml(title)}</strong>
            <span>${escapeHtml(text)}</span>
        </div>
    `;
}

function skeletonRows(colspan, rows = 5) {
    return Array.from({ length: rows }).map(() => `
        <tr>
            <td colspan="${colspan}">
                <div class="skeleton skeleton-line" style="width:${55 + Math.random() * 35}%"></div>
            </td>
        </tr>
    `).join('');
}

function debounce(fn, wait = 280) {
    let timer = null;
    return (...args) => {
        clearTimeout(timer);
        timer = setTimeout(() => fn(...args), wait);
    };
}

function initShell() {
    const toggle = document.getElementById('menuToggle');
    const sidebar = document.querySelector('.sidebar');
    if (toggle && sidebar) {
        toggle.addEventListener('click', event => {
            event.stopPropagation();
            sidebar.classList.toggle('open');
        });
        document.addEventListener('click', event => {
            if (sidebar.classList.contains('open') && !sidebar.contains(event.target)) {
                sidebar.classList.remove('open');
            }
        });
        sidebar.querySelectorAll('a').forEach(link => {
            link.addEventListener('click', () => sidebar.classList.remove('open'));
        });
    }

    const backdrop = document.getElementById('drawerBackdrop');
    if (backdrop) {
        backdrop.addEventListener('click', closeDrawer);
    }
    document.addEventListener('keydown', event => {
        if (event.key === 'Escape') closeDrawer();
    });

    initAuthChip();
}

function roleLabel(role) {
    if (role === 'ROLE_ADMIN') return '系统管理员';
    if (role === 'ROLE_TEACHER') return '教师账号';
    if (role === 'ROLE_STUDENT') return '学生账号';
    return role || '已登录';
}

async function initAuthChip() {
    const token = localStorage.getItem('sms_token');
    const avatar = document.getElementById('userAvatar');
    const nameEl = document.getElementById('userDisplayName');
    const roleEl = document.getElementById('userRoleText');
    const logoutBtn = document.getElementById('logoutBtn');
    if (!avatar || !nameEl || !roleEl) return;

    const resetGuest = () => {
        localStorage.removeItem('sms_token');
        localStorage.removeItem('sms_user');
        avatar.textContent = '演';
        nameEl.textContent = '演示模式';
        roleEl.textContent = '点击登录账号';
        if (logoutBtn) logoutBtn.style.display = 'none';
    };

    if (!token) {
        resetGuest();
        return;
    }

    try {
        const me = await apiGet('/api/auth/me');
        localStorage.setItem('sms_user', JSON.stringify(me));
        avatar.textContent = initials(me.username);
        nameEl.textContent = me.username;
        roleEl.textContent = roleLabel(me.role);
        if (logoutBtn) {
            logoutBtn.style.display = 'grid';
            logoutBtn.onclick = async () => {
                try { await apiPost('/api/auth/logout', {}); } catch (_) {}
                resetGuest();
                showToast('已退出登录');
                if (location.pathname === '/users') location.reload();
            };
        }
    } catch (_) {
        resetGuest();
    }
}

document.addEventListener('DOMContentLoaded', initShell);
