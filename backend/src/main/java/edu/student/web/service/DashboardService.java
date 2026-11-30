package edu.student.web.service;

import edu.student.web.dto.DashboardStats;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * 首页看板聚合服务。
 * 所有统计都在服务层完成，Controller 只负责返回 Result，保持 MVC 分层清晰。
 */
@Service
public class DashboardService {

    private final JdbcTemplate jdbc;

    public DashboardService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record ScoreSummary(
            int scoredCount,
            double passRate,
            double averageScore,
            List<DashboardStats.Bucket> scoreDistribution
    ) {}

    @Transactional(readOnly = true)
    public ScoreSummary scoreSummary() {
        List<Double> scores = jdbc.queryForList(
                """
                SELECT e.score
                FROM sys_enrollment e
                JOIN sys_student s ON s.id = e.student_id
                JOIN sys_course c ON c.id = e.course_id
                WHERE e.deleted = 0 AND s.deleted = 0 AND c.deleted = 0 AND e.score IS NOT NULL
                """,
                BigDecimal.class
        ).stream().map(BigDecimal::doubleValue).toList();

        long passed = scores.stream().filter(s -> s >= 60).count();
        double passRate = scores.isEmpty() ? 0 : round1(passed * 100.0 / scores.size());
        double averageScore = scores.isEmpty() ? 0 : round1(scores.stream().mapToDouble(Double::doubleValue).average().orElse(0));

        return new ScoreSummary(scores.size(), passRate, averageScore, scoreDistribution(scores));
    }

    @Transactional(readOnly = true)
    public DashboardStats overview() {
        long studentCount = count("sys_student");
        long courseCount = count("sys_course");
        long enrollmentCount = count("sys_enrollment");
        ScoreSummary summary = scoreSummary();

        return new DashboardStats(
                studentCount,
                courseCount,
                enrollmentCount,
                summary.scoredCount(),
                summary.passRate(),
                summary.averageScore(),
                genderDistribution(),
                gradeDistribution(),
                courseLoads(),
                summary.scoreDistribution(),
                recentEnrollments()
        );
    }

    private long count(String table) {
        Long value = jdbc.queryForObject("SELECT COUNT(*) FROM " + table + " WHERE deleted = 0", Long.class);
        return value == null ? 0 : value;
    }

    private List<DashboardStats.Bucket> genderDistribution() {
        String sql = """
                SELECT CASE WHEN gender IS NULL OR gender = '' THEN '未填写' ELSE gender END AS label,
                       COUNT(*) AS cnt
                FROM sys_student
                WHERE deleted = 0
                GROUP BY CASE WHEN gender IS NULL OR gender = '' THEN '未填写' ELSE gender END
                ORDER BY cnt DESC, label
                """;
        return jdbc.query(sql, (rs, i) -> new DashboardStats.Bucket(rs.getString("label"), rs.getLong("cnt")));
    }

    private List<DashboardStats.Bucket> gradeDistribution() {
        String sql = """
                SELECT CASE WHEN grade IS NULL OR grade = '' THEN '未填写' ELSE grade END AS label,
                       COUNT(*) AS cnt
                FROM sys_student
                WHERE deleted = 0
                GROUP BY CASE WHEN grade IS NULL OR grade = '' THEN '未填写' ELSE grade END
                ORDER BY label
                """;
        return jdbc.query(sql, (rs, i) -> new DashboardStats.Bucket(rs.getString("label"), rs.getLong("cnt")));
    }

    private List<DashboardStats.CourseLoad> courseLoads() {
        String sql = """
                SELECT c.id, c.course_code, c.course_name, c.capacity, COUNT(e.id) AS enrolled
                FROM sys_course c
                LEFT JOIN sys_enrollment e ON e.course_id = c.id AND e.deleted = 0
                WHERE c.deleted = 0
                GROUP BY c.id, c.course_code, c.course_name, c.capacity
                ORDER BY c.id
                """;
        return jdbc.query(sql, (rs, i) -> new DashboardStats.CourseLoad(
                rs.getLong("id"),
                rs.getString("course_code"),
                rs.getString("course_name"),
                rs.getInt("capacity"),
                rs.getLong("enrolled")
        ));
    }

    private List<DashboardStats.Bucket> scoreDistribution(List<Double> scores) {
        long b90 = 0, b80 = 0, b70 = 0, b60 = 0, b00 = 0;
        for (Double score : scores) {
            if (score >= 90) b90++;
            else if (score >= 80) b80++;
            else if (score >= 70) b70++;
            else if (score >= 60) b60++;
            else b00++;
        }
        List<DashboardStats.Bucket> result = new ArrayList<>();
        result.add(new DashboardStats.Bucket("90-100", b90));
        result.add(new DashboardStats.Bucket("80-89", b80));
        result.add(new DashboardStats.Bucket("70-79", b70));
        result.add(new DashboardStats.Bucket("60-69", b60));
        result.add(new DashboardStats.Bucket("60 以下", b00));
        return result;
    }

    private List<DashboardStats.RecentEnrollment> recentEnrollments() {
        String sql = """
                SELECT e.id, s.student_no, s.name AS student_name,
                       c.course_code, c.course_name, e.status, e.score, e.enroll_time
                FROM sys_enrollment e
                JOIN sys_student s ON s.id = e.student_id
                JOIN sys_course c ON c.id = e.course_id
                WHERE e.deleted = 0 AND s.deleted = 0 AND c.deleted = 0
                ORDER BY e.id DESC
                LIMIT 6
                """;
        return jdbc.query(sql, (rs, i) -> {
            Timestamp ts = rs.getTimestamp("enroll_time");
            BigDecimal score = rs.getBigDecimal("score");
            return new DashboardStats.RecentEnrollment(
                    rs.getLong("id"),
                    rs.getString("student_no"),
                    rs.getString("student_name"),
                    rs.getString("course_code"),
                    rs.getString("course_name"),
                    rs.getString("status"),
                    score == null ? null : score.doubleValue(),
                    ts == null ? null : ts.toLocalDateTime()
            );
        });
    }

    private double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
