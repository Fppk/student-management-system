package edu.student.course.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import edu.student.common.Result;
import edu.student.course.entity.Course;
import edu.student.course.service.CourseService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/courses")
public class CourseApiController {

    private final CourseService courseService;

    public CourseApiController(CourseService courseService) {
        this.courseService = courseService;
    }

    @GetMapping
    public Result<IPage<Course>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword) {
        return Result.ok(courseService.page(page, size, keyword));
    }

    @GetMapping("/{id}")
    public Result<Course> get(@PathVariable Long id) {
        return Result.ok(courseService.getById(id));
    }

    @PostMapping
    public Result<Course> create(@Valid @RequestBody Course course) {
        return Result.ok(courseService.create(course));
    }

    @PutMapping("/{id}")
    public Result<Course> update(@PathVariable Long id, @Valid @RequestBody Course course) {
        return Result.ok(courseService.update(id, course));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        courseService.delete(id);
        return Result.ok();
    }
}
