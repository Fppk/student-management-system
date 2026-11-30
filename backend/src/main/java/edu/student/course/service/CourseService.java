package edu.student.course.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.student.common.BizException;
import edu.student.course.entity.Course;
import edu.student.course.mapper.CourseMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class CourseService {

    private final CourseMapper courseMapper;
    private final JdbcTemplate jdbc;

    public CourseService(CourseMapper courseMapper, JdbcTemplate jdbc) {
        this.courseMapper = courseMapper;
        this.jdbc = jdbc;
    }

    public IPage<Course> page(int page, int size, String keyword) {
        int safePage = Math.max(1, page);
        int safeSize = Math.min(Math.max(1, size), 1000);
        LambdaQueryWrapper<Course> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(Course::getCourseCode, kw)
                    .or().like(Course::getCourseName, kw)
                    .or().like(Course::getTeacher, kw));
        }
        wrapper.orderByAsc(Course::getId);
        IPage<Course> result = courseMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        fillEnrolledCounts(result.getRecords());
        return result;
    }

    private void fillEnrolledCounts(List<Course> courses) {
        if (courses.isEmpty()) return;
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT course_id AS cid, COUNT(*) AS cnt FROM sys_enrollment WHERE deleted = 0 GROUP BY course_id");
        Map<Long, Long> map = new HashMap<>();
        for (Map<String, Object> r : rows) {
            map.put(((Number) r.get("cid")).longValue(), ((Number) r.get("cnt")).longValue());
        }
        for (Course c : courses) {
            c.setEnrolledCount(map.getOrDefault(c.getId(), 0L));
        }
    }

    public Course getById(Long id) {
        Course course = courseMapper.selectById(id);
        if (course == null) {
            throw new BizException(404, "课程不存在，id=" + id);
        }
        fillEnrolledCounts(List.of(course));
        return course;
    }

    @Transactional
    public Course create(Course course) {
        course.setId(null);
        course.setCreateTime(null);
        course.setDeleted(null);
        if (course.getCredit() == null) {
            course.setCredit(new BigDecimal("2.0"));
        }
        if (course.getCapacity() == null) {
            course.setCapacity(60);
        }
        String code = course.getCourseCode().trim();
        Long exists = courseMapper.selectCount(new LambdaQueryWrapper<Course>().eq(Course::getCourseCode, code));
        if (exists != null && exists > 0) {
            throw new BizException(400, "课程代码已存在：" + code);
        }
        course.setCourseCode(code);
        course.setCourseName(course.getCourseName().trim());
        course.setTeacher(trimToNull(course.getTeacher()));
        course.setSemester(trimToNull(course.getSemester()));
        courseMapper.insert(course);
        Course saved = courseMapper.selectById(course.getId());
        saved.setEnrolledCount(0L);
        return saved;
    }

    @Transactional
    public Course update(Long id, Course req) {
        Course existing = courseMapper.selectByIdForUpdate(id);
        if (existing == null) {
            throw new BizException(404, "课程不存在，id=" + id);
        }
        String newCode = req.getCourseCode().trim();
        if (!newCode.equals(existing.getCourseCode())) {
            Long dup = courseMapper.selectCount(new LambdaQueryWrapper<Course>()
                    .eq(Course::getCourseCode, newCode)
                    .ne(Course::getId, id));
            if (dup != null && dup > 0) {
                throw new BizException(400, "课程代码已被其他课程占用：" + newCode);
            }
        }
        existing.setCourseCode(newCode);
        existing.setCourseName(req.getCourseName().trim());
        if (req.getCredit() != null) existing.setCredit(req.getCredit());
        existing.setTeacher(trimToNull(req.getTeacher()));
        if (req.getCapacity() != null) {
            long enrolled = countEnrollments(id);
            if (req.getCapacity() < enrolled) {
                throw new BizException(400, "课程容量不能小于当前已选人数（" + enrolled + " 人）");
            }
            existing.setCapacity(req.getCapacity());
        }
        existing.setSemester(trimToNull(req.getSemester()));
        courseMapper.updateById(existing);
        return getById(id);
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    @Transactional
    public void delete(Long id) {
        getById(id);
        long enrolled = countEnrollments(id);
        if (enrolled > 0) {
            throw new BizException(400, "该课程还有 " + enrolled + " 条选课记录，请先处理选课后再删除");
        }
        courseMapper.hardDeleteById(id);
    }

    private long countEnrollments(Long courseId) {
        Long value = jdbc.queryForObject(
                "SELECT COUNT(*) FROM sys_enrollment WHERE course_id = ? AND deleted = 0",
                Long.class, courseId);
        return value == null ? 0 : value;
    }
}
