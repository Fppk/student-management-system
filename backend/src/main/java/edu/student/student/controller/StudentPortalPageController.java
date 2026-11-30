package edu.student.student.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class StudentPortalPageController {

    @GetMapping("/my")
    public String portal() {
        return "student-portal";
    }
}
