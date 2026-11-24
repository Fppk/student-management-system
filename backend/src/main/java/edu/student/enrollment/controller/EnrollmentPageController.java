package edu.student.enrollment.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class EnrollmentPageController {

    @GetMapping("/enrollments")
    public String page() {
        return "enrollments";
    }
}
