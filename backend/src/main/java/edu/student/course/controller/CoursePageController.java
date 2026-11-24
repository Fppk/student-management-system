package edu.student.course.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class CoursePageController {

    @GetMapping("/courses")
    public String page() {
        return "courses";
    }
}
