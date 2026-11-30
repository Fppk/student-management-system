package edu.student.init;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 首页（Thymeleaf 渲染）：展示系统自检状态与各业务模块统计入口。
 */
@Controller
public class HomeController {

    @GetMapping("/")
    public String index() {
        return "home";
    }
}
