package edu.student.enrollment.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.student.common.BizException;
import edu.student.course.entity.Course;
import edu.student.course.mapper.CourseMapper;
import edu.student.enrollment.entity.Enrollment;
import edu.student.enrollment.mapper.EnrollmentMapper;
import edu.student.student.entity.Student;
import edu.student.student.mapper.StudentMapper;
import edu.student.system.service.AuthContext;
import edu.student.system.service.AuthService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class EnrollmentService {

    private final EnrollmentMapper enrollmentMapper;
    private final StudentMapper studentMapper;
    private final CourseMapper courseMapper;

    public EnrollmentService(
            EnrollmentMapper enrollmentMapper,
            StudentMapper studentMapper,
            CourseMapper courseMapper) {
        this.enrollmentMapper = enrollmentMapper;
        this.studentMapper = studentMapper;
        this.courseMapper = courseMapper;
    }

    public IPage<Enrollment> page(int page, int size, Long studentId, Long courseId) {
        return page(page, size, studentId, courseId, null);
    }

    public IPage<Enrollment> page(int page, int size, Long studentId, Long courseId, String status) {
        int safePage = Math.max(1, page);
        int safeSize = Math.min(Math.max(1, size), 1000);
        AuthService.SessionUser current = AuthContext.current();
        if (current != null && "ROLE_STUDENT".equals(current.role())) {
            if (studentId != null && !studentId.equals(current.studentId())) {
                throw new BizException(403, "仅可查看本人选课记录");
            }
            studentId = current.studentId();
        }
        LambdaQueryWrapper<Enrollment> wrapper = new LambdaQueryWrapper<>();
        if (studentId != null) {
            wrapper.eq(Enrollment::getStudentId, studentId);
        }
        if (courseId != null) {
            wrapper.eq(Enrollment::getCourseId, courseId);
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(Enrollment::getStatus, status.trim());
        }
        wrapper.orderByDesc(Enrollment::getId);
        IPage<Enrollment> result = enrollmentMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        fillNames(result.getRecords());
        return result;
    }

    private void fillNames(List<Enrollment> list) {
        if (list.isEmpty()) return;
        Set<Long> sIds = list.stream().map(Enrollment::getStudentId).collect(Collectors.toSet());
        Set<Long> cIds = list.stream().map(Enrollment::getCourseId).collect(Collectors.toSet());
        Map<Long, Student> sMap = studentMapper.selectByIds(sIds).stream()
                .collect(Collectors.toMap(Student::getId, s -> s));
        Map<Long, Course> cMap = courseMapper.selectByIds(cIds).stream()
                .collect(Collectors.toMap(Course::getId, c -> c));
        for (Enrollment e : list) {
            Student s = sMap.get(e.getStudentId());
            if (s != null) {
                e.setStudentNo(s.getStudentNo());
                e.setStudentName(s.getName());
            }
            Course c = cMap.get(e.getCourseId());
            if (c != null) {
                e.setCourseCode(c.getCourseCode());
                e.setCourseName(c.getCourseName());
                e.setCredit(c.getCredit());
                e.setTeacher(c.getTeacher());
            }
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public Enrollment enroll(Long studentId, Long courseId) {
        AuthService.SessionUser currentUser = AuthContext.current();
        if (currentUser != null && "ROLE_STUDENT".equals(currentUser.role())) {
            if (studentId == null) {
                studentId = currentUser.studentId();
            } else if (!studentId.equals(currentUser.studentId())) {
                throw new BizException(403, "仅可为本人选课");
            }
        }
        if (studentId == null || courseId == null) {
            throw new BizException(400, "请选择学生和课程");
        }
        Student student = studentMapper.selectById(studentId);
        if (student == null) {
            throw new BizException(404, "学生不存在，id=" + studentId);
        }
        Course course = courseMapper.selectByIdForUpdate(courseId);
        if (course == null) {
            throw new BizException(404, "课程不存在，id=" + courseId);
        }
        Long dup = enrollmentMapper.selectCount(new LambdaQueryWrapper<Enrollment>()
                .eq(Enrollment::getStudentId, studentId)
                .eq(Enrollment::getCourseId, courseId));
        if (dup != null && dup > 0) {
            throw new BizException(400, student.getName() + " 已选过《" + course.getCourseName() + "》");
        }
        Long current = enrollmentMapper.selectCount(new LambdaQueryWrapper<Enrollment>()
                .eq(Enrollment::getCourseId, courseId));
        int cap = course.getCapacity() == null ? 60 : course.getCapacity();
        if (current != null && current >= cap) {
            throw new BizException(400, "《" + course.getCourseName() + "》已达容量上限（" + cap + " 人）");
        }

        Enrollment enrollment = new Enrollment();
        enrollment.setStudentId(studentId);
        enrollment.setCourseId(courseId);
        enrollment.setStatus("已选");
        enrollmentMapper.insert(enrollment);

        Enrollment saved = enrollmentMapper.selectById(enrollment.getId());
        fillNames(List.of(saved));
        return saved;
    }

    @Transactional(rollbackFor = Exception.class)
    public void drop(Long id) {
        Enrollment existing = enrollmentMapper.selectById(id);
        if (existing == null) {
            throw new BizException(404, "选课记录不存在，id=" + id);
        }
        AuthService.SessionUser currentUser = AuthContext.current();
        if (currentUser != null && "ROLE_STUDENT".equals(currentUser.role())
                && !existing.getStudentId().equals(currentUser.studentId())) {
            throw new BizException(403, "仅可退选本人课程");
        }
        if (existing.getScore() != null || "已修".equals(existing.getStatus())) {
            throw new BizException(400, "该课程已录入成绩，不允许退课");
        }
        enrollmentMapper.hardDeleteById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateScore(Long id, BigDecimal score) {
        if (score == null || score.compareTo(BigDecimal.ZERO) < 0 || score.compareTo(new BigDecimal("100")) > 0) {
            throw new BizException(400, "成绩必须在 0 ~ 100 之间");
        }
        if (score.stripTrailingZeros().scale() > 2) {
            throw new BizException(400, "成绩最多保留两位小数");
        }
        Enrollment existing = enrollmentMapper.selectById(id);
        if (existing == null) {
            throw new BizException(404, "选课记录不存在，id=" + id);
        }
        existing.setScore(score);
        existing.setStatus("已修");
        enrollmentMapper.updateById(existing);
    }
}
