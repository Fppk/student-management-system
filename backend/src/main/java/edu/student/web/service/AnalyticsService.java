package edu.student.web.service;

import edu.student.web.dto.AnalyticsOverview;
import edu.student.web.dto.DashboardStats;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 成绩分析：复用 DashboardService 的总体指标，再补充排名与课程/专业维度。
 */
@Service
public class AnalyticsService {

    private final DashboardService dashboardService;
    private final JdbcTemplate jdbc;

    public AnalyticsService(DashboardService dashboardService, JdbcTemplate jdbc) {
        this.dashboardService = dashboardService;
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public AnalyticsOverview overview() {
        DashboardService.ScoreSummary summary = dashboardService.scoreSummary();
        List<AnalyticsOverview.Bucket> scoreDistribution = summary.scoreDistribution().stream()
                .map(bucket -> new AnalyticsOverview.Bucket(bucket.label(), bucket.value()))
                .toList();

        return new AnalyticsOverview(
                summary.scoredCount(),
                summary.averageScore(),
                summary.passRate(),
                scoreDistribution,
                studentRanks(),
                courseScores(),
                majorAverages()
        );
    }

    private List<AnalyticsOverview.StudentRank> studentRanks() {
        String sql = """
                SELECT s.id, s.student_no, s.name, s.major,
                       AVG(e.score) AS avg_score, COUNT(e.score) AS course_count
                FROM sys_enrollment e
                JOIN sys_student s ON s.id = e.student_id
                WHERE e.deleted = 0 AND s.deleted = 0 AND e.score IS NOT NULL
                GROUP BY s.id, s.student_no, s.name, s.major
                ORDER BY avg_score DESC, course_count DESC, s.student_no
                LIMIT 10
                """;
        List<AnalyticsOverview.StudentRank> result = new ArrayList<>();
        jdbc.query(sql, rs -> {
            int rank = result.size() + 1;
            result.add(new AnalyticsOverview.StudentRank(
                    rank,
                    rs.getLong("id"),
                    rs.getString("student_no"),
                    rs.getString("name"),
                    rs.getString("major"),
                    round1(rs.getBigDecimal("avg_score")),
                    rs.getLong("course_count")
            ));
        });
        return result;
    }

    private List<AnalyticsOverview.CourseScore> courseScores() {
        String sql = """
                SELECT c.id, c.course_code, c.course_name, c.teacher,
                       AVG(e.score) AS avg_score,
                       SUM(CASE WHEN e.score >= 60 THEN 1 ELSE 0 END) AS passed,
                       COUNT(e.score) AS scored_count,
                       COUNT(e.id) AS enrolled_count
                FROM sys_course c
                LEFT JOIN sys_enrollment e ON e.course_id = c.id AND e.deleted = 0
                WHERE c.deleted = 0
                GROUP BY c.id, c.course_code, c.course_name, c.teacher
                HAVING COUNT(e.score) > 0
                ORDER BY avg_score DESC, c.course_code ASC
                """;
        return jdbc.query(sql, (rs, i) -> {
            long scored = rs.getLong("scored_count");
            long passed = rs.getLong("passed");
            return new AnalyticsOverview.CourseScore(
                    rs.getLong("id"),
                    rs.getString("course_code"),
                    rs.getString("course_name"),
                    rs.getString("teacher"),
                    round1(rs.getBigDecimal("avg_score")),
                    scored == 0 ? 0 : round1(passed * 100.0 / scored),
                    scored,
                    rs.getLong("enrolled_count")
            );
        });
    }

    private List<AnalyticsOverview.Metric> majorAverages() {
        String sql = """
                SELECT CASE WHEN s.major IS NULL OR s.major = '' THEN '未填写' ELSE s.major END AS label,
                       AVG(e.score) AS avg_score
                FROM sys_enrollment e
                JOIN sys_student s ON s.id = e.student_id
                WHERE e.deleted = 0 AND s.deleted = 0 AND e.score IS NOT NULL
                GROUP BY CASE WHEN s.major IS NULL OR s.major = '' THEN '未填写' ELSE s.major END
                ORDER BY avg_score DESC
                """;
        return jdbc.query(sql, (rs, i) -> new AnalyticsOverview.Metric(
                rs.getString("label"),
                round1(rs.getBigDecimal("avg_score"))
        ));
    }

    private double round1(BigDecimal value) {
        return value == null ? 0 : round1(value.doubleValue());
    }

    private double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
