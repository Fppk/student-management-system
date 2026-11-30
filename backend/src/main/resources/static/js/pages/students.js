(function () {
    const state = { page: 1, size: 8, total: 0, pages: 1, keyword: '', major: '' };
    const rows = new Map();

    const tbody = document.getElementById('studentTableBody');
    const dialog = document.getElementById('studentDialog');
    const form = document.getElementById('studentForm');
    const majorFilter = document.getElementById('studentMajorFilter');

    async function loadMajors() {
        if (!majorFilter) return;
        try {
            const majors = await apiGet('/api/students/majors');
            const current = state.major;
            majorFilter.innerHTML = '<option value="">全部专业</option>' +
                (majors || []).map(m => `<option value="${escapeHtml(m)}">${escapeHtml(m)}</option>`).join('');
            majorFilter.value = (majors || []).includes(current) ? current : '';
            state.major = majorFilter.value;
        } catch (_) {
            // 专业列表加载失败时保留默认“全部专业”选项，不影响主表格加载
        }
    }

    async function load() {
        tbody.innerHTML = skeletonRows(7);
        try {
            const params = new URLSearchParams({
                page: state.page,
                size: state.size,
                keyword: state.keyword
            });
            if (state.major) {
                params.set('major', state.major);
            }
            const page = await apiGet(`/api/students?${params}`);
            state.total = Number(page.total || 0);
            state.pages = Math.max(1, Number(page.pages || 1));
            const records = page.records || [];
            if (!records.length && state.page > 1 && state.total > 0) {
                state.page = state.pages;
                return load();
            }
            state.page = Math.min(state.page, state.pages);
            renderRows(records);
            document.getElementById('studentPageInfo').textContent =
                `共 ${formatNumber(state.total)} 名学生 · 第 ${state.page} / ${state.pages} 页`;
            renderPager(document.getElementById('studentPager'), state.page, state.pages, pageNo => {
                state.page = pageNo;
                load();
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
            const hint = isAdminRole() ? '点击右上角新增学生' : '当前筛选条件下暂无匹配学生';
            tbody.innerHTML = `<tr><td colspan="7">${emptyState('暂无学生', hint)}</td></tr>`;
            return;
        }

        tbody.innerHTML = records.map(item => `
            <tr>
                <td>
                    <div style="display:flex;align-items:center;gap:10px;">
                        <div class="recent-avatar">${escapeHtml(initials(item.name))}</div>
                        <div>
                            <button type="button" class="btn-ghost" data-action="detail" data-id="${item.id}"
                                    style="padding:0;border:0;background:transparent;color:var(--text);font-weight:700;">
                                ${escapeHtml(item.name)}
                            </button>
                            <div class="muted text-sm">${escapeHtml(item.createTime ? formatDateTime(item.createTime) : '')}</div>
                        </div>
                    </div>
                </td>
                <td class="mono">${escapeHtml(item.studentNo)}</td>
                <td><span class="badge ${item.gender === '女' ? 'badge-amber' : 'badge-blue'}">${escapeHtml(item.gender || '-')}</span></td>
                <td>${escapeHtml(item.grade || '-')}</td>
                <td>${escapeHtml(item.major || '-')}</td>
                <td>${escapeHtml(item.phone || '-')}</td>
                <td>
                    <div class="row-actions">
                        <button class="btn btn-sm" type="button" data-action="detail" data-id="${item.id}">详情</button>
                        <button class="btn btn-sm admin-only" type="button" data-action="edit" data-id="${item.id}">编辑</button>
                        <button class="btn btn-sm btn-danger admin-only" type="button" data-action="delete" data-id="${item.id}">删除</button>
                    </div>
                </td>
            </tr>
        `).join('');
    }

    async function openDetail(id) {
        openDrawer('studentDrawer');
        const body = document.getElementById('studentDrawerBody');
        body.innerHTML = '<div class="skeleton skeleton-line"></div><div class="skeleton skeleton-line"></div><div class="skeleton skeleton-line"></div>';
        try {
            const data = await apiGet(`/api/students/${id}/transcript`);
            document.getElementById('studentDrawerTitle').textContent = `${data.name} · 成绩单`;
            body.innerHTML = `
                <div class="profile">
                    <div class="profile-avatar">${escapeHtml(initials(data.name))}</div>
                    <div class="profile-meta">
                        <h3>${escapeHtml(data.name)}</h3>
                        <p>${escapeHtml(data.studentNo)} · ${escapeHtml(data.major || '未填写专业')}</p>
                        <div class="badges">
                            <span class="badge badge-blue">${escapeHtml(data.grade || '未填写年级')}</span>
                            <span class="badge ${data.gender === '女' ? 'badge-amber' : 'badge-slate'}">${escapeHtml(data.gender || '未填写')}</span>
                        </div>
                    </div>
                </div>
                <div class="info-grid">
                    <div class="info-item"><span>联系电话</span><strong>${escapeHtml(data.phone || '-')}</strong></div>
                    <div class="info-item"><span>已选课程</span><strong>${formatNumber((data.courses || []).length)} 门</strong></div>
                    <div class="info-item"><span>所属年级</span><strong>${escapeHtml(data.grade || '-')}</strong></div>
                    <div class="info-item"><span>所在专业</span><strong>${escapeHtml(data.major || '-')}</strong></div>
                </div>
                <div class="mini-stats">
                    <div class="mini-stat"><span>已选学分</span><strong>${formatNumber(data.totalCredits, 1)}</strong></div>
                    <div class="mini-stat"><span>已获学分</span><strong>${formatNumber(data.earnedCredits, 1)}</strong></div>
                    <div class="mini-stat"><span>GPA</span><strong>${formatNumber(data.gpa, 2)}</strong></div>
                </div>
                <div class="section-title">
                    <span>课程成绩（${(data.courses || []).length} 条记录）</span>
                    <a class="btn btn-primary btn-sm" href="/enrollments?studentId=${data.id}">${isAdminRole() ? '选课与录分' : '去录分'}</a>
                </div>
                ${renderTranscript(data.courses || [])}
            `;
        } catch (error) {
            body.innerHTML = emptyState('加载失败', error.message);
            showToast(error.message, 'error');
        }
    }

    function renderTranscript(courses) {
        if (!courses.length) {
            return emptyState('暂无成绩记录', '该学生还没有选课或录入成绩');
        }
        return `
            <div class="table-wrap">
                <table class="data-table">
                    <thead>
                    <tr><th>课程</th><th>学分</th><th>成绩</th><th>绩点</th><th>状态</th></tr>
                    </thead>
                    <tbody>
                    ${courses.map(course => `
                        <tr>
                            <td>
                                <strong>${escapeHtml(course.courseName)}</strong>
                                <div class="muted text-sm">${escapeHtml(course.courseCode)}</div>
                            </td>
                            <td>${formatNumber(course.credit, 1)}</td>
                            <td>${scoreBadge(course.score)}</td>
                            <td>${course.gradePoint == null ? '-' : formatNumber(course.gradePoint, 1)}</td>
                            <td><span class="badge ${course.status === '已修' ? 'badge-green' : 'badge-blue'}">${escapeHtml(course.status || '-')}</span></td>
                        </tr>
                    `).join('')}
                    </tbody>
                </table>
            </div>
        `;
    }

    function openCreate() {
        form.reset();
        document.getElementById('studentId').value = '';
        document.getElementById('studentDialogTitle').textContent = '新增学生';
        dialog.showModal();
    }

    async function openEdit(id) {
        try {
            const student = await apiGet(`/api/students/${id}`);
            document.getElementById('studentId').value = student.id;
            document.getElementById('studentNo').value = student.studentNo || '';
            document.getElementById('studentName').value = student.name || '';
            document.getElementById('studentGender').value = student.gender || '';
            document.getElementById('studentGrade').value = student.grade || '';
            document.getElementById('studentMajor').value = student.major || '';
            document.getElementById('studentPhone').value = student.phone || '';
            document.getElementById('studentDialogTitle').textContent = '编辑学生';
            dialog.showModal();
        } catch (error) {
            showToast(error.message, 'error');
        }
    }

    async function save(event) {
        event.preventDefault();
        if (!form.reportValidity()) return;

        const id = document.getElementById('studentId').value;
        const payload = {
            studentNo: document.getElementById('studentNo').value.trim(),
            name: document.getElementById('studentName').value.trim(),
            gender: document.getElementById('studentGender').value,
            grade: document.getElementById('studentGrade').value.trim(),
            major: document.getElementById('studentMajor').value.trim(),
            phone: document.getElementById('studentPhone').value.trim()
        };

        const button = document.getElementById('studentSaveBtn');
        setButtonLoading(button, true, '保存中...');
        try {
            await (id ? apiPut(`/api/students/${id}`, payload) : apiPost('/api/students', payload));
            dialog.close();
            showToast(id ? '学生信息已更新' : '学生已新增');
            await loadMajors();
            load();
        } catch (error) {
            showToast(error.message, 'error');
        } finally {
            setButtonLoading(button, false);
        }
    }

    async function remove(id) {
        const student = rows.get(String(id));
        const name = student?.name || `#${id}`;
        const ok = await confirmAction({
            title: '删除学生',
            message: `确定删除学生「${name}」吗？如果该学生还有选课记录，系统会拒绝删除。`,
            okText: '删除'
        });
        if (!ok) return;

        try {
            await apiDelete(`/api/students/${id}`);
            showToast(`已删除学生：${name}`);
            await loadMajors();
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

    document.getElementById('createStudentBtn').addEventListener('click', openCreate);
    document.getElementById('studentSearchBtn').addEventListener('click', () => {
        state.keyword = document.getElementById('studentKeyword').value.trim();
        state.page = 1;
        load();
    });
    document.getElementById('studentResetBtn').addEventListener('click', () => {
        document.getElementById('studentKeyword').value = '';
        state.keyword = '';
        if (majorFilter) {
            majorFilter.value = '';
        }
        state.major = '';
        state.page = 1;
        load();
    });
    if (majorFilter) {
        majorFilter.addEventListener('change', event => {
            state.major = event.target.value;
            state.page = 1;
            load();
        });
    }
    document.getElementById('studentKeyword').addEventListener('keydown', event => {
        if (event.key === 'Enter') {
            state.keyword = event.target.value.trim();
            state.page = 1;
            load();
        }
    });
    document.getElementById('studentPageSize').addEventListener('change', event => {
        state.size = Number(event.target.value);
        state.page = 1;
        load();
    });
    document.querySelectorAll('[data-close-student-dialog]').forEach(button => {
        button.addEventListener('click', () => dialog.close());
    });
    form.addEventListener('submit', save);

    document.addEventListener('DOMContentLoaded', async () => {
        const me = await window.authReady;
        if (!me) return;
        loadMajors();
        load();
    });
})();
