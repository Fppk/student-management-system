package edu.student.course.service;

import edu.student.common.BizException;
import edu.student.course.dto.CourseRoster;
import edu.student.course.entity.Course;
import edu.student.course.mapper.CourseMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.util.List;

/**
 * 课程详情与选课名单查询。
 */
@Service
public class CourseRosterService {

    private final CourseMapper courseMapper;
    private final JdbcTemplate jdbc;

    public CourseRosterService(CourseMapper courseMapper, JdbcTemplate jdbc) {
        this.courseMapper = courseMapper;
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public CourseRoster get(Long courseId) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            throw new BizException(404, "课程不存在，id=" + courseId);
        }

        String sql = """
                SELECT e.id AS enrollment_id, s.student_no, s.name, s.gender, s.major,
                       e.score, e.status, e.enroll_time
                FROM sys_enrollment e
                JOIN sys_student s ON s.id = e.student_id
                WHERE e.course_id = ? AND e.deleted = 0 AND s.deleted = 0
                ORDER BY s.student_no
                """;

        List<CourseRoster.StudentRow> students = jdbc.query(sql, (rs, i) -> {
            Timestamp ts = rs.getTimestamp("enroll_time");
            return new CourseRoster.StudentRow(
                    rs.getLong("enrollment_id"),
                    rs.getString("student_no"),
                    rs.getString("name"),
                    rs.getString("gender"),
                    rs.getString("major"),
                    rs.getBigDecimal("score"),
                    rs.getString("status"),
                    ts == null ? null : ts.toLocalDateTime()
            );
        }, courseId);

        return new CourseRoster(
                course.getId(),
                course.getCourseCode(),
                course.getCourseName(),
                course.getCredit(),
                course.getTeacher(),
                course.getCapacity(),
                course.getSemester(),
                students.size(),
                students
        );
    }
}
