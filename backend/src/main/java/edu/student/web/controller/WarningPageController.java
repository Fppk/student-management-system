package edu.student.web.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class WarningPageController {

    @GetMapping("/warnings")
    public String page() {
        return "warnings";
    }
}
