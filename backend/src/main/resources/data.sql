-- ============================================================
-- 演示种子数据（H2 MODE=MySQL）。由 init Runner 在每次启动时执行；
-- 使用 MERGE 保证幂等：已存在则覆盖，不会重复灌入。
-- 学号/课程编码均为虚构，便于演示与答辩。
-- ============================================================

-- 学生（10 人）
MERGE INTO sys_student (student_no, name, gender, grade, major, phone) KEY (student_no) VALUES
 ('2024002201', '张三', '男', '2024', '计算机科学与技术', '13800000001'),
 ('2024002202', '李四', '女', '2024', '计算机科学与技术', '13800000002'),
 ('2024002203', '王五', '男', '2024', '软件工程',         '13800000003'),
 ('2024002204', '赵六', '女', '2024', '软件工程',         '13800000004'),
 ('2024002205', '钱七', '男', '2024', '网络工程',         '13800000005'),
 ('2024002206', '孙八', '女', '2024', '人工智能',         '13800000006'),
 ('2024002207', '周九', '男', '2024', '数据科学',         '13800000007'),
 ('2024002208', '吴十', '女', '2024', '人工智能',         '13800000008'),
 ('2024002209', '郑一一', '男', '2023', '计算机科学与技术', '13800000009'),
 ('2024002210', '王二二', '女', '2023', '软件工程',         '13800000010');

-- 课程（6 门）
MERGE INTO sys_course (course_code, course_name, credit, teacher, capacity, semester) KEY (course_code) VALUES
 ('CS101', '程序设计基础',       3.0, '张老师', 80, '2026-2027-1'),
 ('CS102', '数据结构',           3.0, '李老师', 80, '2026-2027-1'),
 ('CS201', '数据库原理',         2.5, '王老师', 60, '2026-2027-1'),
 ('CS202', '操作系统',           3.0, '赵老师', 60, '2026-2027-1'),
 ('CS301', '软件工程',           2.0, '钱老师', 90, '2026-2027-1'),
 ('CS401', '人工智能导论',       2.0, '孙老师', 50, '2026-2027-1');

-- 系统用户（含管理员、教师及 10 名内置学生账号，支持明文或 $sha256$ 摘要）
MERGE INTO sys_user (username, password, role, student_id) KEY (username) VALUES
 ('admin',      'admin123',   'ROLE_ADMIN',   NULL),
 ('teacher',    'teacher123', 'ROLE_TEACHER', NULL),
 ('2024002201', 'student123', 'ROLE_STUDENT', (SELECT id FROM sys_student WHERE student_no = '2024002201')),
 ('2024002202', 'student123', 'ROLE_STUDENT', (SELECT id FROM sys_student WHERE student_no = '2024002202')),
 ('2024002203', 'student123', 'ROLE_STUDENT', (SELECT id FROM sys_student WHERE student_no = '2024002203')),
 ('2024002204', 'student123', 'ROLE_STUDENT', (SELECT id FROM sys_student WHERE student_no = '2024002204')),
 ('2024002205', 'student123', 'ROLE_STUDENT', (SELECT id FROM sys_student WHERE student_no = '2024002205')),
 ('2024002206', 'student123', 'ROLE_STUDENT', (SELECT id FROM sys_student WHERE student_no = '2024002206')),
 ('2024002207', 'student123', 'ROLE_STUDENT', (SELECT id FROM sys_student WHERE student_no = '2024002207')),
 ('2024002208', 'student123', 'ROLE_STUDENT', (SELECT id FROM sys_student WHERE student_no = '2024002208')),
 ('2024002209', 'student123', 'ROLE_STUDENT', (SELECT id FROM sys_student WHERE student_no = '2024002209')),
 ('2024002210', 'student123', 'ROLE_STUDENT', (SELECT id FROM sys_student WHERE student_no = '2024002210'));

-- 选课与成绩演示数据（10 条：覆盖高分、及格、未录成绩及触发学业预警案例）
MERGE INTO sys_enrollment (student_id, course_id, score, status) KEY (student_id, course_id) VALUES
 ((SELECT id FROM sys_student WHERE student_no = '2024002201'), (SELECT id FROM sys_course WHERE course_code = 'CS101'), 92.0, '已修'),
 ((SELECT id FROM sys_student WHERE student_no = '2024002201'), (SELECT id FROM sys_course WHERE course_code = 'CS102'), 86.5, '已修'),
 ((SELECT id FROM sys_student WHERE student_no = '2024002201'), (SELECT id FROM sys_course WHERE course_code = 'CS201'), NULL, '已选'),
 ((SELECT id FROM sys_student WHERE student_no = '2024002202'), (SELECT id FROM sys_course WHERE course_code = 'CS101'), 95.0, '已修'),
 ((SELECT id FROM sys_student WHERE student_no = '2024002202'), (SELECT id FROM sys_course WHERE course_code = 'CS202'), 88.0, '已修'),
 ((SELECT id FROM sys_student WHERE student_no = '2024002203'), (SELECT id FROM sys_course WHERE course_code = 'CS102'), 52.0, '已修'),
 ((SELECT id FROM sys_student WHERE student_no = '2024002203'), (SELECT id FROM sys_course WHERE course_code = 'CS201'), 45.0, '已修'),
 ((SELECT id FROM sys_student WHERE student_no = '2024002203'), (SELECT id FROM sys_course WHERE course_code = 'CS301'), 74.0, '已修'),
 ((SELECT id FROM sys_student WHERE student_no = '2024002204'), (SELECT id FROM sys_course WHERE course_code = 'CS301'), 81.5, '已修'),
 ((SELECT id FROM sys_student WHERE student_no = '2024002204'), (SELECT id FROM sys_course WHERE course_code = 'CS401'), 58.0, '已修');