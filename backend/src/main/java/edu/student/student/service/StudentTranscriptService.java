package edu.student.student.service;

import edu.student.common.BizException;
import edu.student.student.dto.StudentTranscript;
import edu.student.student.entity.Student;
import edu.student.student.mapper.StudentMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * 学生成绩单服务：读取学生 + 选课/成绩，计算总学分、已获学分与 GPA。
 */
@Service
public class StudentTranscriptService {

    private final StudentMapper studentMapper;
    private final JdbcTemplate jdbc;

    public StudentTranscriptService(StudentMapper studentMapper, JdbcTemplate jdbc) {
        this.studentMapper = studentMapper;
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public StudentTranscript get(Long studentId) {
        Student student = studentMapper.selectById(studentId);
        if (student == null) {
            throw new BizException(404, "学生不存在，id=" + studentId);
        }

        String sql = """
                SELECT e.id AS enrollment_id, c.course_code, c.course_name, c.credit,
                       e.score, e.status, e.enroll_time
                FROM sys_enrollment e
                JOIN sys_course c ON c.id = e.course_id
                WHERE e.student_id = ? AND e.deleted = 0 AND c.deleted = 0
                ORDER BY e.id
                """;

        List<StudentTranscript.CourseRow> rows = jdbc.query(sql, (rs, i) -> {
            BigDecimal credit = rs.getBigDecimal("credit");
            BigDecimal score = rs.getBigDecimal("score");
            Timestamp ts = rs.getTimestamp("enroll_time");
            return new StudentTranscript.CourseRow(
                    rs.getLong("enrollment_id"),
                    rs.getString("course_code"),
                    rs.getString("course_name"),
                    credit == null ? BigDecimal.ZERO : credit,
                    score,
                    rs.getString("status"),
                    score == null ? null : gradePoint(score),
                    ts == null ? null : ts.toLocalDateTime()
            );
        }, studentId);

        BigDecimal totalCredits = BigDecimal.ZERO;
        BigDecimal earnedCredits = BigDecimal.ZERO;
        BigDecimal weightedPoints = BigDecimal.ZERO;
        BigDecimal gpaCredits = BigDecimal.ZERO;

        for (StudentTranscript.CourseRow row : rows) {
            BigDecimal credit = row.credit() == null ? BigDecimal.ZERO : row.credit();
            totalCredits = totalCredits.add(credit);
            if (row.score() != null) {
                gpaCredits = gpaCredits.add(credit);
                weightedPoints = weightedPoints.add(credit.multiply(BigDecimal.valueOf(row.gradePoint())));
                if (row.score().compareTo(BigDecimal.valueOf(60)) >= 0) {
                    earnedCredits = earnedCredits.add(credit);
                }
            }
        }

        double gpa = gpaCredits.compareTo(BigDecimal.ZERO) == 0
                ? 0
                : weightedPoints.divide(gpaCredits, 2, RoundingMode.HALF_UP).doubleValue();

        return new StudentTranscript(
                student.getId(),
                student.getStudentNo(),
                student.getName(),
                student.getGender(),
                student.getGrade(),
                student.getMajor(),
                student.getPhone(),
                rows,
                totalCredits,
                earnedCredits,
                gpa
        );
    }

    /**
     * 常见 4.0 制绩点换算；不同学校规则不同，后续可抽成配置。
     */
    private double gradePoint(BigDecimal score) {
        double v = score.doubleValue();
        if (v >= 90) return 4.0;
        if (v >= 85) return 3.7;
        if (v >= 82) return 3.3;
        if (v >= 78) return 3.0;
        if (v >= 75) return 2.7;
        if (v >= 72) return 2.3;
        if (v >= 68) return 2.0;
        if (v >= 64) return 1.5;
        if (v >= 60) return 1.0;
        return 0.0;
    }
}
