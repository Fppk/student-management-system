(function () {
    async function load() {
        const me = await window.authReady;
        if (!me) return;
        try {
            const data = await apiGet('/api/analytics/overview');
            const scoredCount = Number(data.scoredCount || 0);
            setText('analyticsScored', formatNumber(scoredCount));
            setText('analyticsAverage', scoredCount > 0 ? formatNumber(data.averageScore, 1) : '--');
            setText('analyticsPassRate', scoredCount > 0 ? `${formatNumber(data.passRate, 1)}%` : '--');
            renderBars('analyticsScoreChart', data.scoreDistribution || [], '条');
            renderMajorBars(data.majorAverages || []);
            renderStudentRanks(data.studentRanks || []);
            renderCourseRanks(data.courseScores || []);
        } catch (error) {
            showToast(error.message || '成绩分析加载失败', 'error');
        }
    }

    function setText(id, text) {
        const el = document.getElementById(id);
        if (el) el.textContent = text;
    }

    function renderBars(containerId, items, suffix) {
        const container = document.getElementById(containerId);
        if (!container) return;
        if (!items.length) {
            container.innerHTML = emptyState('暂无成绩', '录入成绩后这里会自动更新');
            return;
        }
        const max = Math.max(...items.map(item => Number(item.value || 0)), 1);
        container.innerHTML = items.map(item => {
            const val = Number(item.value || 0);
            const width = val <= 0 ? 0 : Math.max(3, val / max * 100);
            return `
                <div class="bar-item">
                    <div class="bar-head">
                        <span>${escapeHtml(item.label)}</span>
                        <strong>${formatNumber(val)}${suffix}</strong>
                    </div>
                    <div class="bar-track"><div class="bar-fill" style="width:${width}%"></div></div>
                </div>
            `;
        }).join('');
    }

    function renderMajorBars(items) {
        const container = document.getElementById('analyticsMajorChart');
        if (!items.length) {
            container.innerHTML = emptyState('暂无专业成绩', '录入成绩后这里会自动更新');
            return;
        }
        const max = Math.max(...items.map(item => Number(item.value || 0)), 100);
        container.innerHTML = items.map(item => {
            const width = Math.max(3, Number(item.value || 0) / max * 100);
            return `
                <div class="bar-item">
                    <div class="bar-head">
                        <span>${escapeHtml(item.label)}</span>
                        <strong>${formatNumber(item.value, 1)} 分</strong>
                    </div>
                    <div class="bar-track"><div class="bar-fill" style="width:${width}%"></div></div>
                </div>
            `;
        }).join('');
    }

    function renderStudentRanks(items) {
        const tbody = document.getElementById('analyticsStudentRanks');
        if (!items.length) {
            tbody.innerHTML = `<tr><td colspan="5">${emptyState('暂无排名', '至少录入一条成绩后生成排名')}</td></tr>`;
            return;
        }
        tbody.innerHTML = items.map(item => {
            const rankClass = item.rank === 1 ? 'gold' : item.rank === 2 ? 'silver' : item.rank === 3 ? 'bronze' : '';
            return `
                <tr>
                    <td><span class="rank-badge ${rankClass}">${item.rank}</span></td>
                    <td>
                        <strong>${escapeHtml(item.name)}</strong>
                        <div class="muted text-sm">${escapeHtml(item.studentNo)}</div>
                    </td>
                    <td>${escapeHtml(item.major || '-')}</td>
                    <td>${scoreBadge(item.averageScore)}</td>
                    <td>${formatNumber(item.courseCount)} 门</td>
                </tr>
            `;
        }).join('');
    }

    function renderCourseRanks(items) {
        const container = document.getElementById('analyticsCourseRanks');
        if (!items.length) {
            container.innerHTML = emptyState('暂无课程成绩', '录入成绩后生成课程排名');
            return;
        }
        container.innerHTML = items.map((item, index) => {
            const pass = Math.max(0, Math.min(100, Number(item.passRate || 0)));
            return `
                <div class="ranking-item">
                    <span class="rank-badge ${index === 0 ? 'gold' : index === 1 ? 'silver' : index === 2 ? 'bronze' : ''}">${index + 1}</span>
                    <div class="rank-name">
                        <strong>${escapeHtml(item.courseName)}</strong>
                        <span>${escapeHtml(item.courseCode)} · ${escapeHtml(item.teacher || '未指定教师')}</span>
                        <div class="progress" style="margin-top:6px;">
                            <div class="progress-bar ${pass < 60 ? 'warn' : ''}" style="width:${pass}%"></div>
                        </div>
                    </div>
                    <div class="ranking-score">
                        ${formatNumber(item.averageScore, 1)} 分
                        <span>及格率 ${formatNumber(item.passRate, 1)}%</span>
                    </div>
                </div>
            `;
        }).join('');
    }

    document.addEventListener('DOMContentLoaded', load);
})();
