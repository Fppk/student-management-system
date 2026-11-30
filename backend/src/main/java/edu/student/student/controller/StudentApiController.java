package edu.student.student.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import edu.student.common.BizException;
import edu.student.common.Result;
import edu.student.student.dto.StudentTranscript;
import edu.student.student.entity.Student;
import edu.student.student.service.StudentService;
import edu.student.student.service.StudentTranscriptService;
import edu.student.system.service.AuthContext;
import edu.student.system.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/students")
public class StudentApiController {

    private final StudentService studentService;
    private final StudentTranscriptService transcriptService;

    public StudentApiController(StudentService studentService, StudentTranscriptService transcriptService) {
        this.studentService = studentService;
        this.transcriptService = transcriptService;
    }

    @GetMapping
    public Result<IPage<Student>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String major) {
        return Result.ok(studentService.page(page, size, keyword, major));
    }

    @GetMapping("/majors")
    public Result<List<String>> majors() {
        return Result.ok(studentService.listMajors());
    }

    @GetMapping("/{id}")
    public Result<Student> get(@PathVariable Long id) {
        return Result.ok(studentService.getById(id));
    }

    @GetMapping("/{id}/transcript")
    public Result<StudentTranscript> transcript(@PathVariable Long id) {
        AuthService.SessionUser current = AuthContext.current();
        if (current != null && "ROLE_STUDENT".equals(current.role()) && !id.equals(current.studentId())) {
            throw new BizException(403, "仅可查看本人成绩单");
        }
        return Result.ok(transcriptService.get(id));
    }

    @PostMapping
    public Result<Student> create(@Valid @RequestBody Student student) {
        return Result.ok(studentService.create(student));
    }

    @PutMapping("/{id}")
    public Result<Student> update(@PathVariable Long id, @Valid @RequestBody Student student) {
        return Result.ok(studentService.update(id, student));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        studentService.delete(id);
        return Result.ok();
    }
}
