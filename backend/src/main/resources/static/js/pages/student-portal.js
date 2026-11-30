(function () {
    const enrollBody = document.getElementById('myEnrollmentsBody');
    const catalogBody = document.getElementById('catalogBody');
    const warningBanner = document.getElementById('myWarningBanner');
    const catalogKeywordInput = document.getElementById('catalogKeyword');
    let enrolledCodes = new Set();
    let allCatalogCourses = [];
    let catalogKeyword = '';

    async function loadPortal() {
        const me = await window.authReady;
        if (!me) return;
        try {
            const [transcript, coursesPage] = await Promise.all([
                apiGet('/api/my/transcript'),
                apiGet('/api/courses?page=1&size=1000')
            ]);
            renderTranscript(transcript);
            allCatalogCourses = coursesPage.records || [];
            renderCatalog(filterCatalog());
        } catch (error) {
            showToast(error.message || '加载个人信息失败', 'error');
        }
    }

    function filterCatalog() {
        const kw = catalogKeyword.trim().toLowerCase();
        if (!kw) return allCatalogCourses;
        return allCatalogCourses.filter(c =>
            (c.courseCode || '').toLowerCase().includes(kw) ||
            (c.courseName || '').toLowerCase().includes(kw) ||
            (c.teacher || '').toLowerCase().includes(kw) ||
            (c.semester || '').toLowerCase().includes(kw)
        );
    }

    function syncSidebarActive(targetHash) {
        const hash = targetHash || window.location.hash || '#transcriptSection';
        document.querySelectorAll('.sidebar .nav-link').forEach(link => {
            link.classList.toggle('active', link.getAttribute('href') === hash);
        });
    }

    function renderTranscript(data) {
        document.getElementById('portalWelcome').textContent = `${data.name} · 个人学业中心`;
        const gradeText = data.grade ? `${data.grade} 级` : '未填写年级';
        document.getElementById('portalSub').textContent =
            `学号 ${data.studentNo} · ${gradeText} · ${data.major || '未填写专业'}`;
        document.getElementById('myTotalCredits').textContent = formatNumber(data.totalCredits, 1);
        document.getElementById('myEarnedCredits').textContent = formatNumber(data.earnedCredits, 1);
        document.getElementById('myGpa').textContent = formatNumber(data.gpa, 2);

        const courses = data.courses || [];
        enrolledCodes = new Set(courses.map(c => c.courseCode));

        const failed = courses.filter(c => c.score != null && Number(c.score) < 60);
        if (warningBanner) {
            if (failed.length > 0) {
                const details = failed.map(c =>
                    `《${escapeHtml(c.courseName)}》(${formatScoreValue(Number(c.score))} 分)`
                ).join('、');
                warningBanner.innerHTML = `
                    <div class="warning-banner">
                        <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" style="flex:0 0 auto;margin-top:1px;">
                            <path d="M12 4 2.5 20h19L12 4Z"/>
                            <path d="M12 10v5M12 17.6v.4"/>
                        </svg>
                        <div>
                            <strong>学业提醒：你有 ${failed.length} 门课程成绩未及格（&lt; 60 分）</strong>
                            <p>涉及课程：${details}，请关注重修或学业辅导安排。</p>
                        </div>
                    </div>
                `;
            } else {
                warningBanner.innerHTML = '';
            }
        }

        if (!courses.length) {
            enrollBody.innerHTML = `<tr><td colspan="6">${emptyState('暂未选课', '可在下方课程目录中选择课程')}</td></tr>`;
            return;
        }
        enrollBody.innerHTML = courses.map(c => {
            const scored = c.score != null || c.status === '已修';
            return `
                <tr>
                    <td>
                        <strong>${escapeHtml(c.courseName)}</strong>
                        <div class="muted text-sm mono">${escapeHtml(c.courseCode)}</div>
                    </td>
                    <td>${formatNumber(c.credit, 1)}</td>
                    <td><span class="badge ${scored ? 'badge-green' : 'badge-blue'}">${escapeHtml(c.status || '-')}</span></td>
                    <td>${scoreBadge(c.score)}</td>
                    <td>${c.gradePoint == null ? '-' : formatNumber(c.gradePoint, 1)}</td>
                    <td>
                        <div class="row-actions">
                            ${scored
                                ? '<span class="muted text-sm">已结课</span>'
                                : `<button class="btn btn-sm btn-danger" type="button" data-drop-id="${c.enrollmentId}" data-course-name="${escapeAttr(c.courseName)}">退课</button>`}
                        </div>
                    </td>
                </tr>
            `;
        }).join('');
    }

    function renderCatalog(courses) {
        if (!courses.length) {
            const msg = catalogKeyword.trim() ? '换个关键词试试' : '';
            catalogBody.innerHTML = `<tr><td colspan="6">${emptyState('暂无匹配课程', msg)}</td></tr>`;
            return;
        }
        catalogBody.innerHTML = courses.map(c => {
            const capacity = Number(c.capacity || 0);
            const enrolled = Number(c.enrolledCount || 0);
            const percent = capacity > 0 ? Math.min(100, Math.round(enrolled * 100 / capacity)) : 0;
            const tone = percent >= 100 ? 'full' : percent >= 80 ? 'warn' : '';
            const already = enrolledCodes.has(c.courseCode);
            const full = enrolled >= capacity;
            return `
                <tr>
                    <td>
                        <strong>${escapeHtml(c.courseName)}</strong>
                        <div class="muted text-sm mono">${escapeHtml(c.courseCode)}</div>
                    </td>
                    <td>${escapeHtml(c.teacher || '-')}</td>
                    <td>${formatNumber(c.credit, 1)}</td>
                    <td>
                        <div class="progress-meta"><span>${enrolled} / ${capacity}</span><span>${percent}%</span></div>
                        <div class="progress"><div class="progress-bar ${tone}" style="width:${percent}%"></div></div>
                    </td>
                    <td>${escapeHtml(c.semester || '-')}</td>
                    <td>
                        <div class="row-actions">
                            ${already
                                ? '<span class="badge badge-slate">已选</span>'
                                : full
                                    ? '<span class="badge badge-red">已满</span>'
                                    : `<button class="btn btn-sm btn-primary" type="button" data-enroll-id="${c.id}" data-course-name="${escapeAttr(c.courseName)}">选课</button>`}
                        </div>
                    </td>
                </tr>
            `;
        }).join('');
    }

    enrollBody.addEventListener('click', async event => {
        const btn = event.target.closest('button[data-drop-id]');
        if (!btn) return;
        const ok = await confirmAction({
            title: '退课确认',
            message: `确定退选《${btn.dataset.courseName}》吗？`,
            okText: '退课'
        });
        if (!ok) return;
        try {
            await apiDelete(`/api/my/enrollments/${btn.dataset.dropId}`);
            showToast('退课成功');
            loadPortal();
        } catch (error) {
            showToast(error.message || '退课失败', 'error');
        }
    });

    catalogBody.addEventListener('click', async event => {
        const btn = event.target.closest('button[data-enroll-id]');
        if (!btn) return;
        setButtonLoading(btn, true, '选课中...');
        try {
            await apiPost('/api/my/enrollments', { courseId: Number(btn.dataset.enrollId) });
            showToast(`已成功选修《${btn.dataset.courseName}》`);
            loadPortal();
        } catch (error) {
            showToast(error.message || '选课失败', 'error');
        } finally {
            setButtonLoading(btn, false);
        }
    });

    if (catalogKeywordInput) {
        catalogKeywordInput.addEventListener('input', event => {
            catalogKeyword = event.target.value;
            renderCatalog(filterCatalog());
        });
    }

    document.querySelectorAll('.sidebar .nav-link[href^="#"]').forEach(link => {
        link.addEventListener('click', () => syncSidebarActive(link.getAttribute('href')));
    });
    window.addEventListener('hashchange', () => syncSidebarActive());

    document.addEventListener('DOMContentLoaded', () => {
        syncSidebarActive();
        loadPortal();
    });
})();
