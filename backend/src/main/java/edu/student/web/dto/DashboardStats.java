package edu.student.web.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 首页数据看板聚合结果。
 * 用 record 明确接口结构，避免前端直接依赖数据库字段。
 */
public record DashboardStats(
        long studentCount,
        long courseCount,
        long enrollmentCount,
        long scoredCount,
        double passRate,
        double averageScore,
        List<Bucket> genderDistribution,
        List<Bucket> gradeDistribution,
        List<CourseLoad> courseLoads,
        List<Bucket> scoreDistribution,
        List<RecentEnrollment> recentEnrollments
) {
    public record Bucket(String label, long value) {
    }

    public record CourseLoad(Long id, String code, String name, int capacity, long enrolled) {
        public int percent() {
            if (capacity <= 0) {
                return 0;
            }
            return (int) Math.min(100, Math.round(enrolled * 100.0 / capacity));
        }
    }

    public record RecentEnrollment(
            Long id,
            String studentNo,
            String studentName,
            String courseCode,
            String courseName,
            String status,
            Double score,
            LocalDateTime enrollTime
    ) {
    }
}
