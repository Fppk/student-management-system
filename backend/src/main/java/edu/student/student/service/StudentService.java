package edu.student.student.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.student.common.BizException;
import edu.student.student.entity.Student;
import edu.student.student.mapper.StudentMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class StudentService {

    private final StudentMapper studentMapper;
    private final JdbcTemplate jdbc;

    public StudentService(StudentMapper studentMapper, JdbcTemplate jdbc) {
        this.studentMapper = studentMapper;
        this.jdbc = jdbc;
    }

    public IPage<Student> page(int page, int size, String keyword) {
        return page(page, size, keyword, null);
    }

    /**
     * 分页查询学生列表，支持按学号/姓名关键字模糊搜索与按专业精确筛选。
     */
    public IPage<Student> page(int page, int size, String keyword, String major) {
        LambdaQueryWrapper<Student> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(Student::getStudentNo, kw).or().like(Student::getName, kw));
        }
        if (StringUtils.hasText(major)) {
            wrapper.eq(Student::getMajor, major.trim());
        }
        wrapper.orderByAsc(Student::getId);
        return studentMapper.selectPage(new Page<>(page, size), wrapper);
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

    public Student create(Student student) {
        student.setId(null);
        student.setCreateTime(null);
        student.setDeleted(null);
        if (!StringUtils.hasText(student.getGender())) {
            student.setGender("男");
        }
        Long exists = studentMapper.selectCount(new LambdaQueryWrapper<Student>()
                .eq(Student::getStudentNo, student.getStudentNo().trim()));
        if (exists != null && exists > 0) {
            throw new BizException(400, "学号已存在：" + student.getStudentNo());
        }
        student.setStudentNo(student.getStudentNo().trim());
        student.setName(student.getName().trim());
        student.setGrade(trimNullable(student.getGrade()));
        student.setMajor(trimNullable(student.getMajor()));
        student.setPhone(trimNullable(student.getPhone()));
        studentMapper.insert(student);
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
        existing.setGender(StringUtils.hasText(req.getGender()) ? req.getGender().trim() : "男");
        existing.setGrade(trimNullable(req.getGrade()));
        existing.setMajor(trimNullable(req.getMajor()));
        existing.setPhone(trimNullable(req.getPhone()));
        studentMapper.updateById(existing);
        if (!newNo.equals(oldNo)) {
            jdbc.update("UPDATE sys_user SET username = ? WHERE student_id = ? AND role = 'ROLE_STUDENT'", newNo, id);
        }
        return studentMapper.selectById(id);
    }

    private String trimNullable(String value) {
        return value == null ? null : value.trim();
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
        studentMapper.hardDeleteById(id);
    }
}
