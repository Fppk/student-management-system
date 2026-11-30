(function () {
    const state = { page: 1, size: 8, total: 0, pages: 1, keyword: '' };
    const rows = new Map();

    const tbody = document.getElementById('courseTableBody');
    const dialog = document.getElementById('courseDialog');
    const form = document.getElementById('courseForm');

    async function load() {
        tbody.innerHTML = skeletonRows(6);
        try {
            const params = new URLSearchParams({
                page: state.page,
                size: state.size,
                keyword: state.keyword
            });
            const page = await apiGet(`/api/courses?${params}`);
            state.total = Number(page.total || 0);
            state.pages = Math.max(1, Number(page.pages || 1));
            const records = page.records || [];
            if (!records.length && state.page > 1 && state.total > 0) {
                state.page = state.pages;
                return load();
            }
            state.page = Math.min(state.page, state.pages);
            renderRows(records);
            document.getElementById('coursePageInfo').textContent =
                `共 ${formatNumber(state.total)} 门课程 · 第 ${state.page} / ${state.pages} 页`;
            renderPager(document.getElementById('coursePager'), state.page, state.pages, pageNo => {
                state.page = pageNo;
                load();
            });
        } catch (error) {
            tbody.innerHTML = `<tr><td colspan="6">${emptyState('加载失败', error.message)}</td></tr>`;
            showToast(error.message, 'error');
        }
    }

    function renderRows(records) {
        rows.clear();
        records.forEach(item => rows.set(String(item.id), item));

        if (!records.length) {
            const hint = isAdminRole() ? '点击右上角新增课程' : '当前筛选条件下暂无匹配课程';
            tbody.innerHTML = `<tr><td colspan="6">${emptyState('暂无课程', hint)}</td></tr>`;
            return;
        }

        tbody.innerHTML = records.map(item => {
            const capacity = Number(item.capacity || 0);
            const enrolled = Number(item.enrolledCount || 0);
            const percent = capacity > 0 ? Math.min(100, Math.round(enrolled * 100 / capacity)) : 0;
            const tone = percent >= 100 ? 'full' : percent >= 80 ? 'warn' : '';
            return `
                <tr>
                    <td>
                        <button type="button" class="btn-ghost" data-action="detail" data-id="${item.id}"
                                style="padding:0;border:0;background:transparent;color:var(--text);font-weight:700;">
                            ${escapeHtml(item.courseName)}
                        </button>
                        <div class="muted text-sm mono">${escapeHtml(item.courseCode)}</div>
                    </td>
                    <td>${escapeHtml(item.teacher || '-')}</td>
                    <td>${formatNumber(item.credit, 1)}</td>
                    <td>
                        <div class="progress-meta"><span>${enrolled} / ${capacity}</span><span>${percent}%</span></div>
                        <div class="progress"><div class="progress-bar ${tone}" style="width:${percent}%"></div></div>
                    </td>
                    <td>${escapeHtml(item.semester || '-')}</td>
                    <td>
                        <div class="row-actions">
                            <button class="btn btn-sm" type="button" data-action="detail" data-id="${item.id}">名单</button>
                            <button class="btn btn-sm admin-only" type="button" data-action="edit" data-id="${item.id}">编辑</button>
                            <button class="btn btn-sm btn-danger admin-only" type="button" data-action="delete" data-id="${item.id}">删除</button>
                        </div>
                    </td>
                </tr>
            `;
        }).join('');
    }

    async function openDetail(id) {
        openDrawer('courseDrawer');
        const body = document.getElementById('courseDrawerBody');
        body.innerHTML = '<div class="skeleton skeleton-line"></div><div class="skeleton skeleton-line"></div><div class="skeleton skeleton-line"></div>';
        try {
            const data = await apiGet(`/api/courses/${id}/roster`);
            document.getElementById('courseDrawerTitle').textContent = `${data.courseName} · 选课名单`;
            const capacity = Number(data.capacity || 0);
            const enrolled = Number(data.enrolledCount || 0);
            const percent = capacity > 0 ? Math.min(100, Math.round(enrolled * 100 / capacity)) : 0;
            body.innerHTML = `
                <div class="profile">
                    <div class="profile-avatar">${escapeHtml((data.courseCode || 'C').slice(0, 2))}</div>
                    <div class="profile-meta">
                        <h3>${escapeHtml(data.courseName)}</h3>
                        <p>${escapeHtml(data.courseCode)} · ${escapeHtml(data.teacher || '未指定教师')}</p>
                        <div class="badges">
                            <span class="badge badge-blue">${formatNumber(data.credit, 1)} 学分</span>
                            <span class="badge badge-slate">${escapeHtml(data.semester || '未填写学期')}</span>
                        </div>
                    </div>
                </div>
                <div class="mini-stats">
                    <div class="mini-stat"><span>已选人数</span><strong>${enrolled}</strong></div>
                    <div class="mini-stat"><span>课程容量</span><strong>${capacity}</strong></div>
                    <div class="mini-stat"><span>使用率</span><strong>${percent}%</strong></div>
                </div>
                <div class="progress-meta"><span>容量使用</span><span>${enrolled} / ${capacity}</span></div>
                <div class="progress" style="margin-bottom:18px;"><div class="progress-bar ${percent >= 100 ? 'full' : percent >= 80 ? 'warn' : ''}" style="width:${percent}%"></div></div>
                <div class="section-title">
                    <span>选课学生（${(data.students || []).length} 人）</span>
                    <a class="btn btn-primary btn-sm" href="/enrollments?courseId=${data.id}">${isAdminRole() ? '管理选课 / 录分' : '去录分'}</a>
                </div>
                ${renderRoster(data.students || [])}
            `;
        } catch (error) {
            body.innerHTML = emptyState('加载失败', error.message);
            showToast(error.message, 'error');
        }
    }

    function renderRoster(students) {
        if (!students.length) {
            return emptyState('暂无学生选课', '去选课与成绩页面添加选课记录');
        }
        return `
            <div class="table-wrap">
                <table class="data-table">
                    <thead>
                    <tr><th>学生</th><th>专业</th><th>成绩</th><th>状态</th></tr>
                    </thead>
                    <tbody>
                    ${students.map(student => `
                        <tr>
                            <td>
                                <strong>${escapeHtml(student.name)}</strong>
                                <div class="muted text-sm mono">${escapeHtml(student.studentNo)}</div>
                            </td>
                            <td>${escapeHtml(student.major || '-')}</td>
                            <td>${scoreBadge(student.score)}</td>
                            <td><span class="badge ${student.status === '已修' ? 'badge-green' : 'badge-blue'}">${escapeHtml(student.status || '-')}</span></td>
                        </tr>
                    `).join('')}
                    </tbody>
                </table>
            </div>
        `;
    }

    function openCreate() {
        form.reset();
        document.getElementById('courseId').value = '';
        document.getElementById('courseCredit').value = '2.0';
        document.getElementById('courseCapacity').value = '60';
        document.getElementById('courseSemester').value = '2026-2027-1';
        document.getElementById('courseDialogTitle').textContent = '新增课程';
        document.getElementById('courseCapacityHint').textContent = '至少为 1';
        dialog.showModal();
    }

    async function openEdit(id) {
        try {
            const course = await apiGet(`/api/courses/${id}`);
            document.getElementById('courseId').value = course.id;
            document.getElementById('courseCode').value = course.courseCode || '';
            document.getElementById('courseName').value = course.courseName || '';
            document.getElementById('courseCredit').value = course.credit ?? 2.0;
            document.getElementById('courseTeacher').value = course.teacher || '';
            document.getElementById('courseCapacity').value = course.capacity ?? 60;
            document.getElementById('courseSemester').value = course.semester || '';
            document.getElementById('courseDialogTitle').textContent = '编辑课程';
            document.getElementById('courseCapacityHint').textContent =
                `当前已选 ${course.enrolledCount ?? 0} 人，容量不能小于该值`;
            dialog.showModal();
        } catch (error) {
            showToast(error.message, 'error');
        }
    }

    async function save(event) {
        event.preventDefault();
        if (!form.reportValidity()) return;

        const id = document.getElementById('courseId').value;
        const payload = {
            courseCode: document.getElementById('courseCode').value.trim(),
            courseName: document.getElementById('courseName').value.trim(),
            credit: Number(document.getElementById('courseCredit').value || 2.0),
            teacher: document.getElementById('courseTeacher').value.trim(),
            capacity: Number(document.getElementById('courseCapacity').value || 60),
            semester: document.getElementById('courseSemester').value.trim()
        };

        const button = document.getElementById('courseSaveBtn');
        setButtonLoading(button, true, '保存中...');
        try {
            await (id ? apiPut(`/api/courses/${id}`, payload) : apiPost('/api/courses', payload));
            dialog.close();
            showToast(id ? '课程信息已更新' : '课程已新增');
            load();
        } catch (error) {
            showToast(error.message, 'error');
        } finally {
            setButtonLoading(button, false);
        }
    }

    async function remove(id) {
        const course = rows.get(String(id));
        const name = course?.courseName || `#${id}`;
        const ok = await confirmAction({
            title: '删除课程',
            message: `确定删除课程《${name}》吗？如果还有学生选课，系统会拒绝删除。`,
            okText: '删除'
        });
        if (!ok) return;

        try {
            await apiDelete(`/api/courses/${id}`);
            showToast(`已删除课程：${name}`);
            load();
        } catch (error) {
            showToast(error.message, 'error');
        }
    }

    tbody.addEventListener('click', event => {
        const button = event.target.closest('button[data-action]');
        if (!button) return;
        const id = button.dataset.id;
        if (button.dataset.action === 'detail') openDetail(id);
        if (button.dataset.action === 'edit') openEdit(id);
        if (button.dataset.action === 'delete') remove(id);
    });

    document.getElementById('createCourseBtn').addEventListener('click', openCreate);
    document.getElementById('courseSearchBtn').addEventListener('click', () => {
        state.keyword = document.getElementById('courseKeyword').value.trim();
        state.page = 1;
        load();
    });
    document.getElementById('courseResetBtn').addEventListener('click', () => {
        document.getElementById('courseKeyword').value = '';
        state.keyword = '';
        state.page = 1;
        load();
    });
    document.getElementById('courseKeyword').addEventListener('keydown', event => {
        if (event.key === 'Enter') {
            state.keyword = event.target.value.trim();
            state.page = 1;
            load();
        }
    });
    document.getElementById('coursePageSize').addEventListener('change', event => {
        state.size = Number(event.target.value);
        state.page = 1;
        load();
    });
    document.querySelectorAll('[data-close-course-dialog]').forEach(button => {
        button.addEventListener('click', () => dialog.close());
    });
    form.addEventListener('submit', save);

    document.addEventListener('DOMContentLoaded', async () => {
        const me = await window.authReady;
        if (!me) return;
        load();
    });
})();
