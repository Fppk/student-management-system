(function () {
    const tbody = document.getElementById('warningTableBody');
    let minFails = 2;

    async function load() {
        const me = await window.authReady;
        if (!me) return;
        tbody.innerHTML = skeletonRows(8);
        try {
            const data = await apiGet(`/api/warnings/overview?minFails=${minFails}`);
            renderRows(data);
            document.getElementById('warningPageInfo').textContent =
                `共 ${formatNumber(data.warnedCount)} 名学生触发预警 · 涉及 ${formatNumber(data.totalFailedCourses)} 门次不及格（挂科 ≥ ${minFails} 门）`;
        } catch (error) {
            tbody.innerHTML = `<tr><td colspan="8">${emptyState('加载失败', error.message)}</td></tr>`;
            showToast(error.message, 'error');
        }
    }

    function renderRows(data) {
        const students = data.students || [];
        if (!students.length) {
            tbody.innerHTML = `<tr><td colspan="8">${emptyState('暂无预警学生', '所有学生成绩正常，可下调阈值查看')}</td></tr>`;
            return;
        }
        tbody.innerHTML = students.map((student, index) => `
            <tr>
                <td><span class="rank-badge ${index === 0 ? 'gold' : index === 1 ? 'silver' : index === 2 ? 'bronze' : ''}">${index + 1}</span></td>
                <td>
                    <strong>${escapeHtml(student.name)}</strong>
                    <div class="muted text-sm mono">${escapeHtml(student.studentNo)}</div>
                </td>
                <td>
                    ${escapeHtml(student.major || '-')}
                    <div class="muted text-sm">${student.grade ? `${escapeHtml(student.grade)} 级` : '未填写年级'}</div>
                </td>
                <td class="muted">${formatNumber(student.scoredCount)}</td>
                <td><span class="badge badge-red">挂 ${formatNumber(student.failedCount)} 门</span></td>
                <td>${scoreBadge(student.averageScore)}</td>
                <td class="wrap-cell">
                    <div class="badges" style="display:flex;gap:6px;flex-wrap:wrap;">
                        ${(student.failedCourses || []).map(course => `
                            <span class="badge badge-red">${escapeHtml(course.courseCode)} ${escapeHtml(course.courseName)} · ${formatScoreValue(Number(course.score))} 分</span>
                        `).join('')}
                    </div>
                </td>
                <td>
                    <div class="row-actions">
                        <a class="btn btn-sm" href="/enrollments?studentId=${student.studentId}">去处理</a>
                    </div>
                </td>
            </tr>
        `).join('');
    }

    document.getElementById('warningThreshold').addEventListener('change', event => {
        minFails = Number(event.target.value);
        load();
    });

    document.addEventListener('DOMContentLoaded', load);
})();
