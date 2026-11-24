package edu.student.course.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 课程详情 + 选课名单。
 */
public record CourseRoster(
        Long id,
        String courseCode,
        String courseName,
        BigDecimal credit,
        String teacher,
        Integer capacity,
        String semester,
        long enrolledCount,
        List<StudentRow> students
) {
    public record StudentRow(
            Long enrollmentId,
            String studentNo,
            String name,
            String gender,
            String major,
            BigDecimal score,
            String status,
            LocalDateTime enrollTime
    ) {
    }
}
