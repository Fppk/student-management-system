package edu.student.student.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.student.common.BizException;
import edu.student.student.entity.Student;
import edu.student.student.mapper.StudentMapper;
import edu.student.system.service.AuthService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class StudentService {

    private final StudentMapper studentMapper;
    private final JdbcTemplate jdbc;
    private final AuthService authService;

    public StudentService(StudentMapper studentMapper, JdbcTemplate jdbc, AuthService authService) {
        this.studentMapper = studentMapper;
        this.jdbc = jdbc;
        this.authService = authService;
    }

    public IPage<Student> page(int page, int size, String keyword) {
        return page(page, size, keyword, null);
    }

    /**
     * 分页查询学生列表，支持按学号/姓名关键字模糊搜索与按专业精确筛选。
     */
    public IPage<Student> page(int page, int size, String keyword, String major) {
        int safePage = Math.max(1, page);
        int safeSize = Math.min(Math.max(1, size), 1000);
        LambdaQueryWrapper<Student> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(Student::getStudentNo, kw).or().like(Student::getName, kw));
        }
        if (StringUtils.hasText(major)) {
            wrapper.eq(Student::getMajor, major.trim());
        }
        wrapper.orderByAsc(Student::getId);
        return studentMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
    }

    /**
     * 查询所有已录入的非空专业名称列表（去重并排序）。
     */
    public List<String> listMajors() {
        return jdbc.queryForList(
                "SELECT DISTINCT TRIM(major) AS major FROM sys_student WHERE deleted = 0 AND major IS NOT NULL AND TRIM(major) <> '' ORDER BY major",
                String.class);
    }

    public Student getById(Long id) {
        Student student = studentMapper.selectById(id);
        if (student == null) {
            throw new BizException(404, "学生不存在，id=" + id);
        }
        return student;
    }

    @Transactional
    public Student create(Student student) {
        student.setId(null);
        student.setCreateTime(null);
        student.setDeleted(null);
        String no = student.getStudentNo().trim();
        Long exists = studentMapper.selectCount(new LambdaQueryWrapper<Student>()
                .eq(Student::getStudentNo, no));
        if (exists != null && exists > 0) {
            throw new BizException(400, "学号已存在：" + no);
        }
        Long userDup = jdbc.queryForObject(
                "SELECT COUNT(*) FROM sys_user WHERE username = ?",
                Long.class, no);
        if (userDup != null && userDup > 0) {
            throw new BizException(400, "系统登录用户名已被占用，无法使用学号：" + no);
        }
        student.setStudentNo(no);
        student.setName(student.getName().trim());
        student.setGender(student.getGender() == null ? "男" : trimToNull(student.getGender()));
        student.setGrade(trimToNull(student.getGrade()));
        student.setMajor(trimToNull(student.getMajor()));
        student.setPhone(trimToNull(student.getPhone()));
        studentMapper.insert(student);
        jdbc.update(
                "INSERT INTO sys_user (username, password, role, student_id) VALUES (?, 'student123', 'ROLE_STUDENT', ?)",
                no, student.getId());
        return studentMapper.selectById(student.getId());
    }

    @Transactional
    public Student update(Long id, Student req) {
        Student existing = getById(id);
        String oldNo = existing.getStudentNo();
        String newNo = req.getStudentNo().trim();
        if (!newNo.equals(oldNo)) {
            Long dup = studentMapper.selectCount(new LambdaQueryWrapper<Student>()
                    .eq(Student::getStudentNo, newNo)
                    .ne(Student::getId, id));
            if (dup != null && dup > 0) {
                throw new BizException(400, "学号已被其他学生占用：" + newNo);
            }
            Long userDup = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM sys_user WHERE username = ? AND (student_id IS NULL OR student_id <> ?)",
                    Long.class, newNo, id);
            if (userDup != null && userDup > 0) {
                throw new BizException(400, "系统登录用户名已被占用，无法变更为学号：" + newNo);
            }
        }
        existing.setStudentNo(newNo);
        existing.setName(req.getName().trim());
        existing.setGender(req.getGender() == null ? existing.getGender() : trimToNull(req.getGender()));
        existing.setGrade(trimToNull(req.getGrade()));
        existing.setMajor(trimToNull(req.getMajor()));
        existing.setPhone(trimToNull(req.getPhone()));
        studentMapper.updateById(existing);
        if (!newNo.equals(oldNo)) {
            jdbc.update("UPDATE sys_user SET username = ? WHERE student_id = ? AND role = 'ROLE_STUDENT'", newNo, id);
            authService.updateUsernameByStudentId(id, newNo);
        }
        return studentMapper.selectById(id);
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    @Transactional
    public void delete(Long id) {
        getById(id);
        Long enrolled = jdbc.queryForObject(
                "SELECT COUNT(*) FROM sys_enrollment WHERE student_id = ? AND deleted = 0",
                Long.class, id);
        if (enrolled != null && enrolled > 0) {
            throw new BizException(400, "该学生还有 " + enrolled + " 条选课记录，请先退课后再删除");
        }
        jdbc.update("DELETE FROM sys_user WHERE student_id = ? AND role = 'ROLE_STUDENT'", id);
        authService.revokeByStudentId(id);
        studentMapper.hardDeleteById(id);
    }
}
