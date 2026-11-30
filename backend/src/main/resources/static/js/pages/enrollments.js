(function () {
    const state = { page: 1, size: 8, total: 0, pages: 1, studentId: '', courseId: '', status: '' };
    const rows = new Map();
    const tbody = document.getElementById('enrollmentTableBody');
    const scoreDialog = document.getElementById('scoreDialog');
    const scoreForm = document.getElementById('scoreForm');

    async function loadOptions() {
        const [studentPage, coursePage] = await Promise.all([
            apiGet('/api/students?page=1&size=1000'),
            apiGet('/api/courses?page=1&size=1000')
        ]);
        const students = studentPage.records || [];
        const courses = coursePage.records || [];

        const studentValue = document.getElementById('filterStudent').value;
        const courseValue = document.getElementById('filterCourse').value;
        const enrollStudentValue = document.getElementById('enrollStudent').value;
        const enrollCourseValue = document.getElementById('enrollCourse').value;

        const studentOptions = students.map(item =>
            `<option value="${item.id}">${escapeHtml(item.studentNo)} - ${escapeHtml(item.name)}</option>`
        ).join('');
        const courseOptions = courses.map(item =>
            `<option value="${item.id}">${escapeHtml(item.courseCode)} - ${escapeHtml(item.courseName)} (${item.enrolledCount ?? 0}/${item.capacity ?? 0})</option>`
        ).join('');

        document.getElementById('enrollStudent').innerHTML =
            `<option value="">请选择学生</option>${studentOptions}`;
        document.getElementById('enrollCourse').innerHTML =
            `<option value="">请选择课程</option>${courseOptions}`;
        document.getElementById('filterStudent').innerHTML =
            `<option value="">全部学生</option>${studentOptions}`;
        document.getElementById('filterCourse').innerHTML =
            `<option value="">全部课程</option>${courseOptions}`;

        document.getElementById('filterStudent').value = studentValue;
        document.getElementById('filterCourse').value = courseValue;
        if (enrollStudentValue) document.getElementById('enrollStudent').value = enrollStudentValue;
        if (enrollCourseValue) document.getElementById('enrollCourse').value = enrollCourseValue;
    }

    async function loadData() {
        tbody.innerHTML = skeletonRows(7);
        try {
            const params = new URLSearchParams({ page: state.page, size: state.size });
            if (state.studentId) params.set('studentId', state.studentId);
            if (state.courseId) params.set('courseId', state.courseId);
            if (state.status) params.set('status', state.status);
            const page = await apiGet(`/api/enrollments?${params}`);
            state.total = Number(page.total || 0);
            state.pages = Math.max(1, Number(page.pages || 1));
            const records = page.records || [];
            if (!records.length && state.page > 1 && state.total > 0) {
                state.page = state.pages;
                return loadData();
            }
            state.page = Math.min(state.page, state.pages);
            renderRows(records);
            document.getElementById('enrollmentPageInfo').textContent =
                `共 ${formatNumber(state.total)} 条记录 · 第 ${state.page} / ${state.pages} 页`;
            renderPager(document.getElementById('enrollmentPager'), state.page, state.pages, pageNo => {
                state.page = pageNo;
                loadData();
            });
        } catch (error) {
            tbody.innerHTML = `<tr><td colspan="7">${emptyState('加载失败', error.message)}</td></tr>`;
            showToast(error.message, 'error');
        }
    }

    function renderRows(records) {
        rows.clear();
        records.forEach(item => rows.set(String(item.id), item));
        if (!records.length) {
            const hint = isAdminRole() ? '在上方选择学生和课程进行选课' : '当前筛选条件下暂无选课记录';
            tbody.innerHTML = `<tr><td colspan="7">${emptyState('暂无选课记录', hint)}</td></tr>`;
            return;
        }
        tbody.innerHTML = records.map(item => {
            const scored = item.score != null || item.status === '已修';
            return `
            <tr>
                <td>
                    <strong>${escapeHtml(item.studentName || '-')}</strong>
                    <div class="muted text-sm mono">${escapeHtml(item.studentNo || '')}</div>
                </td>
                <td>
                    <strong>${escapeHtml(item.courseName || '-')}</strong>
                    <div class="muted text-sm mono">${escapeHtml(item.courseCode || '')}</div>
                </td>
                <td>${formatNumber(item.credit, 1)}</td>
                <td><span class="badge ${item.status === '已修' ? 'badge-green' : 'badge-blue'}">${escapeHtml(item.status || '-')}</span></td>
                <td>${scoreBadge(item.score)}</td>
                <td class="muted text-sm">${formatDateTime(item.enrollTime)}</td>
                <td>
                    <div class="row-actions">
                        <button class="btn btn-sm" type="button" data-action="score" data-id="${item.id}">${scored ? '修改成绩' : '录入成绩'}</button>
                        <button class="btn btn-sm btn-danger admin-only" type="button" data-action="drop" data-id="${item.id}"
                                ${scored ? 'disabled title="已录入成绩，不可退课"' : ''}>退课</button>
                    </div>
                </td>
            </tr>
        `;
        }).join('');
    }

    async function enroll() {
        const studentId = document.getElementById('enrollStudent').value;
        const courseId = document.getElementById('enrollCourse').value;
        if (!studentId || !courseId) {
            showToast('请先选择学生和课程', 'error');
            return;
        }
        const button = document.getElementById('enrollBtn');
        setButtonLoading(button, true, '提交中...');
        try {
            await apiPost('/api/enrollments', {
                studentId: Number(studentId),
                courseId: Number(courseId)
            });
            showToast('选课成功');
            await Promise.all([loadOptions(), loadData()]);
        } catch (error) {
            showToast(error.message, 'error');
        } finally {
            setButtonLoading(button, false);
        }
    }

    function openScore(id) {
        const enrollment = rows.get(String(id));
        if (!enrollment) return;
        document.getElementById('scoreEnrollmentId').value = id;
        document.getElementById('scoreValue').value = enrollment.score ?? '';
        document.getElementById('scoreHint').textContent =
            `${enrollment.studentName || ''} · ${enrollment.courseName || ''}，支持 0 ~ 100，最多两位小数`;
        scoreDialog.showModal();
    }

    async function saveScore(event) {
        event.preventDefault();
        if (!scoreForm.reportValidity()) return;
        const id = document.getElementById('scoreEnrollmentId').value;
        const score = Number(document.getElementById('scoreValue').value);
        if (Number.isNaN(score) || score < 0 || score > 100) {
            showToast('成绩必须在 0 ~ 100 之间', 'error');
            return;
        }
        const button = document.getElementById('scoreSaveBtn');
        setButtonLoading(button, true, '保存中...');
        try {
            await apiPut(`/api/enrollments/${id}/score`, { score });
            scoreDialog.close();
            showToast('成绩已保存');
            loadData();
        } catch (error) {
            showToast(error.message, 'error');
        } finally {
            setButtonLoading(button, false);
        }
    }

    async function drop(id) {
        const enrollment = rows.get(String(id));
        const ok = await confirmAction({
            title: '退课确认',
            message: `确定为「${enrollment?.studentName || ''}」退选《${enrollment?.courseName || ''}》吗？`,
            okText: '退课'
        });
        if (!ok) return;
        try {
            await apiDelete(`/api/enrollments/${id}`);
            showToast('退课成功');
            await Promise.all([loadOptions(), loadData()]);
        } catch (error) {
            showToast(error.message, 'error');
        }
    }

    tbody.addEventListener('click', event => {
        const button = event.target.closest('button[data-action]');
        if (!button) return;
        const id = button.dataset.id;
        if (button.dataset.action === 'score') openScore(id);
        if (button.dataset.action === 'drop') drop(id);
    });

    document.getElementById('enrollBtn').addEventListener('click', enroll);
    document.getElementById('filterStudent').addEventListener('change', event => {
        state.studentId = event.target.value;
        state.page = 1;
        loadData();
    });
    document.getElementById('filterCourse').addEventListener('change', event => {
        state.courseId = event.target.value;
        state.page = 1;
        loadData();
    });
    document.getElementById('filterStatus').addEventListener('change', event => {
        state.status = event.target.value;
        state.page = 1;
        loadData();
    });
    document.getElementById('resetFilterBtn').addEventListener('click', () => {
        document.getElementById('filterStudent').value = '';
        document.getElementById('filterCourse').value = '';
        document.getElementById('filterStatus').value = '';
        state.studentId = '';
        state.courseId = '';
        state.status = '';
        state.page = 1;
        loadData();
    });
    document.getElementById('enrollmentPageSize').addEventListener('change', event => {
        state.size = Number(event.target.value);
        state.page = 1;
        loadData();
    });
    document.querySelectorAll('[data-close-score-dialog]').forEach(button => {
        button.addEventListener('click', () => scoreDialog.close());
    });
    scoreForm.addEventListener('submit', saveScore);

    document.addEventListener('DOMContentLoaded', async () => {
        const me = await window.authReady;
        if (!me) return;
        try {
            const urlParams = new URLSearchParams(window.location.search);
            const initStudentId = urlParams.get('studentId') || '';
            const initCourseId = urlParams.get('courseId') || '';

            await loadOptions();
            if (initStudentId) {
                state.studentId = initStudentId;
                document.getElementById('filterStudent').value = initStudentId;
                document.getElementById('enrollStudent').value = initStudentId;
            }
            if (initCourseId) {
                state.courseId = initCourseId;
                document.getElementById('filterCourse').value = initCourseId;
                document.getElementById('enrollCourse').value = initCourseId;
            }
            await loadData();
        } catch (error) {
            showToast(error.message, 'error');
        }
    });
})();
