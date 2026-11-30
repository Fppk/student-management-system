package edu.student.enrollment.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import edu.student.common.Result;
import edu.student.enrollment.entity.Enrollment;
import edu.student.enrollment.service.EnrollmentService;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/enrollments")
public class EnrollmentApiController {

    private final EnrollmentService enrollmentService;

    public EnrollmentApiController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    public record EnrollRequest(Long studentId, Long courseId) {}
    public record ScoreRequest(BigDecimal score) {}

    @GetMapping
    public Result<IPage<Enrollment>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long studentId,
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) String status) {
        return Result.ok(enrollmentService.page(page, size, studentId, courseId, status));
    }

    @PostMapping
    public Result<Enrollment> enroll(@RequestBody EnrollRequest req) {
        return Result.ok(enrollmentService.enroll(req.studentId(), req.courseId()));
    }

    @DeleteMapping("/{id}")
    public Result<Void> drop(@PathVariable Long id) {
        enrollmentService.drop(id);
        return Result.ok();
    }

    @PutMapping("/{id}/score")
    public Result<Void> updateScore(@PathVariable Long id, @RequestBody ScoreRequest req) {
        enrollmentService.updateScore(id, req.score());
        return Result.ok();
    }
}
