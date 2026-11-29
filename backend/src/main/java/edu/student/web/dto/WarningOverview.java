package edu.student.web.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * 学业预警结果：挂科门数达到阈值的学生名单及其挂科明细。
 */
public record WarningOverview(
        long warnedCount,
        long totalFailedCourses,
        List<WarningStudent> students
) {
    public record WarningStudent(
            Long studentId,
            String studentNo,
            String name,
            String major,
            String grade,
            long enrolledCount,
            long scoredCount,
            long failedCount,
            double averageScore,
            List<FailedCourse> failedCourses
    ) {
    }

    public record FailedCourse(
            Long courseId,
            String courseCode,
            String courseName,
            BigDecimal score
    ) {
    }
}
