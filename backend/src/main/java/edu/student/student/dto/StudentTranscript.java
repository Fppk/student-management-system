package edu.student.student.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 学生成绩单：学生基础信息 + 已选课程 + 学分/GPA 汇总。
 */
public record StudentTranscript(
        Long id,
        String studentNo,
        String name,
        String gender,
        String grade,
        String major,
        String phone,
        List<CourseRow> courses,
        BigDecimal totalCredits,
        BigDecimal earnedCredits,
        double gpa
) {
    public record CourseRow(
            Long enrollmentId,
            String courseCode,
            String courseName,
            BigDecimal credit,
            BigDecimal score,
            String status,
            Double gradePoint,
            LocalDateTime enrollTime
    ) {
    }
}
