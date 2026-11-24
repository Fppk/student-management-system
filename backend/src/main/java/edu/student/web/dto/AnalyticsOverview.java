package edu.student.web.dto;

import java.util.List;

/**
 * 成绩分析页：整体指标、分数段、学生排名、课程排名、专业平均分。
 */
public record AnalyticsOverview(
        long scoredCount,
        double averageScore,
        double passRate,
        List<Bucket> scoreDistribution,
        List<StudentRank> studentRanks,
        List<CourseScore> courseScores,
        List<Metric> majorAverages
) {
    public record Bucket(String label, long value) {
    }

    public record StudentRank(
            int rank,
            Long studentId,
            String studentNo,
            String name,
            String major,
            double averageScore,
            long courseCount
    ) {
    }

    public record CourseScore(
            Long courseId,
            String courseCode,
            String courseName,
            String teacher,
            double averageScore,
            double passRate,
            long scoredCount,
            long enrolledCount
    ) {
    }

    public record Metric(String label, double value) {
    }
}
