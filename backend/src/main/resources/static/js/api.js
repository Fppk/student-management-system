/**
 * 轻量 API 客户端：统一处理 Result<T>、HTTP 错误和 JSON 解析。
 */
async function apiRequest(url, options = {}) {
    const token = localStorage.getItem('sms_token');
    const headers = {
        Accept: 'application/json',
        ...(options.body ? { 'Content-Type': 'application/json' } : {}),
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        ...(options.headers || {})
    };

    const response = await fetch(url, { ...options, headers });
    const text = await response.text();
    let payload = null;
    if (text) {
        try {
            payload = JSON.parse(text);
        } catch (e) {
            throw new Error(`接口返回了非 JSON 内容（HTTP ${response.status}）`);
        }
    }

    if (response.status === 401 && window.location.pathname !== '/login') {
        localStorage.removeItem('sms_token');
        localStorage.removeItem('sms_user');
        window.location.replace('/login');
        throw new Error(payload?.message || '请先登录');
    }

    if (!response.ok) {
        throw new Error(payload?.message || `请求失败（HTTP ${response.status}）`);
    }
    if (payload && typeof payload.code === 'number' && payload.code !== 200) {
        throw new Error(payload.message || '请求失败');
    }
    return payload ? payload.data : null;
}

function apiGet(url) {
    return apiRequest(url, { method: 'GET' });
}

function apiPost(url, body) {
    return apiRequest(url, { method: 'POST', body: JSON.stringify(body) });
}

function apiPut(url, body) {
    return apiRequest(url, { method: 'PUT', body: JSON.stringify(body) });
}

function apiDelete(url) {
    return apiRequest(url, { method: 'DELETE' });
}

function escapeHtml(value) {
    return String(value ?? '').replace(/[&<>"']/g, ch => ({
        '&': '&amp;',
        '<': '&lt;',
        '>': '&gt;',
        '"': '&quot;',
        "'": '&#39;'
    }[ch]));
}

function escapeAttr(value) {
    return escapeHtml(value).replace(/`/g, '&#96;');
}

function formatDateTime(value) {
    if (!value) return '-';
    const date = new Date(value);
    if (Number.isNaN(date.getTime())) return String(value).replace('T', ' ').slice(0, 16);
    const pad = n => String(n).padStart(2, '0');
    return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

function formatNumber(value, digits = 0) {
    const n = Number(value);
    if (!Number.isFinite(n)) return '0';
    return n.toLocaleString('zh-CN', {
        minimumFractionDigits: digits,
        maximumFractionDigits: digits
    });
}

function initials(name) {
    const text = String(name ?? '').trim();
    return text ? text.slice(0, 1).toUpperCase() : '?';
}

function formatScoreValue(n) {
    const scaled = n * 10;
    return Math.abs(scaled - Math.round(scaled)) > 1e-6 ? formatNumber(n, 2) : formatNumber(n, 1);
}

function scoreBadge(score) {
    if (score == null) return '<span class="badge badge-slate">未录入</span>';
    const n = Number(score);
    const label = formatScoreValue(n);
    if (n >= 90) return `<span class="badge badge-green">${label}</span>`;
    if (n >= 60) return `<span class="badge badge-blue">${label}</span>`;
    return `<span class="badge badge-red">${label}</span>`;
}
