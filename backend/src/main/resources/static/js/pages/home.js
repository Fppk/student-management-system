(function () {
    const genderColors = {
        '男': '#2563eb',
        '女': '#ec4899',
        '未填写': '#94a3b8'
    };

    async function load() {
        const me = await window.authReady;
        if (!me) return;
        try {
            const data = await apiGet('/api/stats/overview');
            renderStats(data);
            renderGender(data.genderDistribution || []);
            renderBars('gradeChart', data.gradeDistribution || [], { suffix: '人' });
            renderBars('scoreChart', data.scoreDistribution || [], { suffix: '条' });
            renderCourseLoads(data.courseLoads || []);
            renderRecent(data.recentEnrollments || []);
        } catch (error) {
            showToast(error.message || '看板加载失败', 'error');
            ['gradeChart', 'scoreChart', 'courseLoadList', 'recentList'].forEach(id => {
                const el = document.getElementById(id);
                if (el) el.innerHTML = emptyState('加载失败', '请稍后刷新页面');
            });
        }
    }

    function renderStats(data) {
        const scoredCount = Number(data.scoredCount || 0);
        setText('statStudents', formatNumber(data.studentCount));
        setText('statCourses', formatNumber(data.courseCount));
        setText('statEnrollments', formatNumber(data.enrollmentCount));
        setText('statPassRate', scoredCount > 0 ? `${formatNumber(data.passRate, 1)}%` : '--');
        setText('statScoreNote', scoredCount > 0
            ? `已录入成绩 ${formatNumber(scoredCount)} 条 · 平均分 ${formatNumber(data.averageScore, 1)}`
            : '暂无已录入成绩');
    }

    function renderGender(items) {
        const total = items.reduce((sum, item) => sum + Number(item.value || 0), 0);
        setText('genderTotal', formatNumber(total));
        const donut = document.getElementById('genderDonut');
        const legend = document.getElementById('genderLegend');

        if (!total) {
            donut.style.background = 'conic-gradient(#e2e8f0 0 100%)';
            legend.innerHTML = emptyState('暂无学生', '新增学生后这里会显示分布');
            return;
        }

        let cursor = 0;
        const stops = items.map(item => {
            const start = cursor;
            cursor += Number(item.value || 0) / total * 100;
            const color = genderColors[item.label] || '#94a3b8';
            return `${color} ${start}% ${cursor}%`;
        });
        donut.style.background = `conic-gradient(${stops.join(', ')})`;

        legend.innerHTML = items.map(item => `
            <div class="legend-item">
                <span class="legend-dot" style="background:${genderColors[item.label] || '#94a3b8'}"></span>
                <span>${escapeHtml(item.label || '未填写')}</span>
                <strong>${formatNumber(item.value)}</strong>
            </div>
        `).join('');
    }

    function renderBars(containerId, items, options = {}) {
        const container = document.getElementById(containerId);
        if (!container) return;
        if (!items.length) {
            container.innerHTML = emptyState('暂无数据', '录入成绩后这里会自动更新');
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
                        <strong>${formatNumber(val)}${options.suffix || ''}</strong>
                    </div>
                    <div class="bar-track"><div class="bar-fill" style="width:${width}%"></div></div>
                </div>
            `;
        }).join('');
    }

    function renderCourseLoads(items) {
        const container = document.getElementById('courseLoadList');
        if (!items.length) {
            container.innerHTML = emptyState('暂无课程', '新增课程后会显示容量使用率');
            return;
        }
        container.innerHTML = items.map(item => {
            const capacity = Number(item.capacity || 0);
            const enrolled = Number(item.enrolled || 0);
            const percent = capacity > 0 ? Math.min(100, Math.round(enrolled * 100 / capacity)) : 0;
            const tone = percent >= 100 ? 'full' : percent >= 80 ? 'warn' : '';
            return `
                <div class="course-load-row">
                    <div class="course-load-item">
                        <div class="course-load-name">
                            <strong>${escapeHtml(item.name)}</strong>
                            <span>${escapeHtml(item.code)}</span>
                        </div>
                        <div class="progress"><div class="progress-bar ${tone}" style="width:${percent}%"></div></div>
                        <div class="course-load-percent">${percent}%</div>
                    </div>
                    <div class="muted text-sm">已选 ${enrolled} / 容量 ${capacity}</div>
                </div>
            `;
        }).join('');
    }

    function renderRecent(items) {
        const container = document.getElementById('recentList');
        if (!items.length) {
            container.innerHTML = emptyState('暂无选课记录', '去选课页添加第一条记录');
            return;
        }
        container.innerHTML = items.map(item => `
            <div class="recent-item">
                <div class="recent-avatar">${escapeHtml(initials(item.studentName))}</div>
                <div class="recent-meta">
                    <strong>${escapeHtml(item.studentName)} · ${escapeHtml(item.courseName)}</strong>
                    <span>${escapeHtml(item.studentNo)} · ${formatDateTime(item.enrollTime)}</span>
                </div>
                <div class="recent-side">${scoreBadge(item.score)}</div>
            </div>
        `).join('');
    }

    function setText(id, text) {
        const el = document.getElementById(id);
        if (el) el.textContent = text;
    }

    document.addEventListener('DOMContentLoaded', load);
})();
