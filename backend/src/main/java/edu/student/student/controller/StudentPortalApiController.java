package edu.student.student.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import edu.student.common.BizException;
import edu.student.common.Result;
import edu.student.enrollment.entity.Enrollment;
import edu.student.enrollment.service.EnrollmentService;
import edu.student.student.dto.StudentTranscript;
import edu.student.student.service.StudentTranscriptService;
import edu.student.system.service.AuthContext;
import edu.student.system.service.AuthService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/my")
public class StudentPortalApiController {

    private final StudentTranscriptService transcriptService;
    private final EnrollmentService enrollmentService;

    public StudentPortalApiController(
            StudentTranscriptService transcriptService,
            EnrollmentService enrollmentService) {
        this.transcriptService = transcriptService;
        this.enrollmentService = enrollmentService;
    }

    public record MyEnrollRequest(Long courseId) {}

    private Long requireStudentId() {
        AuthService.SessionUser current = AuthContext.current();
        if (current == null || current.studentId() == null) {
            throw new BizException(403, "当前账号未绑定学生档案");
        }
        return current.studentId();
    }

    @GetMapping("/transcript")
    public Result<StudentTranscript> transcript() {
        return Result.ok(transcriptService.get(requireStudentId()));
    }

    @GetMapping("/enrollments")
    public Result<IPage<Enrollment>> enrollments(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String status) {
        return Result.ok(enrollmentService.page(page, size, requireStudentId(), null, status));
    }

    @PostMapping("/enrollments")
    public Result<Enrollment> enroll(@RequestBody MyEnrollRequest req) {
        return Result.ok(enrollmentService.enroll(requireStudentId(), req.courseId()));
    }

    @DeleteMapping("/enrollments/{id}")
    public Result<Void> drop(@PathVariable Long id) {
        requireStudentId();
        enrollmentService.drop(id);
        return Result.ok();
    }
}
