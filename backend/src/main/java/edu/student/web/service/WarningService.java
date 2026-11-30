package edu.student.web.service;

import edu.student.web.dto.WarningOverview;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 学业预警：已录成绩中不及格（< 60 分）门数达到阈值（默认 2 门）的学生名单。
 * 未录入成绩（score 为 NULL）不算挂科：CASE WHEN e.score < 60 对 NULL 判定为假。
 */
@Service
public class WarningService {

    public static final int DEFAULT_MIN_FAILS = 2;

    private final JdbcTemplate jdbc;

    public WarningService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public WarningOverview overview(int minFails) {
        String sql = """
                SELECT s.id, s.student_no, s.name, s.major, s.grade,
                       COUNT(e.id)   AS enrolled_count,
                       COUNT(e.score) AS scored_count,
                       SUM(CASE WHEN e.score < 60 THEN 1 ELSE 0 END) AS failed_count,
                       AVG(e.score)  AS avg_score
                FROM sys_student s
                JOIN sys_enrollment e ON e.student_id = s.id AND e.deleted = 0
                JOIN sys_course c ON c.id = e.course_id AND c.deleted = 0
                WHERE s.deleted = 0
                GROUP BY s.id, s.student_no, s.name, s.major, s.grade
                HAVING SUM(CASE WHEN e.score < 60 THEN 1 ELSE 0 END) >= ?
                ORDER BY failed_count DESC, avg_score ASC, s.student_no
                """;
        List<WarningOverview.WarningStudent> students = jdbc.query(sql, (rs, i) -> new WarningOverview.WarningStudent(
                rs.getLong("id"),
                rs.getString("student_no"),
                rs.getString("name"),
                rs.getString("major"),
                rs.getString("grade"),
                rs.getLong("enrolled_count"),
                rs.getLong("scored_count"),
                rs.getLong("failed_count"),
                round1(rs.getBigDecimal("avg_score")),
                List.of()
        ), minFails);

        fillFailedCourses(students);
        long totalFailedCourses = students.stream().mapToLong(WarningOverview.WarningStudent::failedCount).sum();
        return new WarningOverview(students.size(), totalFailedCourses, students);
    }

    /** 查出全部挂科记录，按学生分组填充到预警名单（只保留名单内学生）。 */
    private void fillFailedCourses(List<WarningOverview.WarningStudent> students) {
        if (students.isEmpty()) {
            return;
        }
        String placeholders = students.stream().map(s -> "?").collect(java.util.stream.Collectors.joining(","));
        Object[] args = students.stream().map(WarningOverview.WarningStudent::studentId).toArray();
        String sql = """
                SELECT e.student_id, c.id AS course_id, c.course_code, c.course_name, e.score
                FROM sys_enrollment e
                JOIN sys_course c ON c.id = e.course_id
                WHERE e.deleted = 0 AND c.deleted = 0 AND e.score < 60
                  AND e.student_id IN (%s)
                ORDER BY e.score
                """.formatted(placeholders);
        Map<Long, List<WarningOverview.FailedCourse>> failedMap = new HashMap<>();
        jdbc.query(sql, rs -> {
            failedMap.computeIfAbsent(rs.getLong("student_id"), k -> new ArrayList<>())
                    .add(new WarningOverview.FailedCourse(
                            rs.getLong("course_id"),
                            rs.getString("course_code"),
                            rs.getString("course_name"),
                            rs.getBigDecimal("score")
                    ));
        }, args);

        List<WarningOverview.WarningStudent> filled = new ArrayList<>(students.size());
        for (WarningOverview.WarningStudent student : students) {
            List<WarningOverview.FailedCourse> courses = failedMap.getOrDefault(student.studentId(), List.of());
            filled.add(new WarningOverview.WarningStudent(
                    student.studentId(), student.studentNo(), student.name(),
                    student.major(), student.grade(),
                    student.enrolledCount(), student.scoredCount(), student.failedCount(),
                    student.averageScore(), courses
            ));
        }
        students.clear();
        students.addAll(filled);
    }

    private double round1(BigDecimal value) {
        return value == null ? 0 : Math.round(value.doubleValue() * 10.0) / 10.0;
    }
}
