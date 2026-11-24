package edu.student.init;

import edu.student.common.Result;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 首页（Thymeleaf 渲染）：展示系统自检状态与各业务模块统计入口。
 */
@Controller
public class HomeController {

    private final InitStatusService status;
    private final JdbcTemplate jdbc;

    public HomeController(InitStatusService status, JdbcTemplate jdbc) {
        this.status = status;
        this.jdbc = jdbc;
    }

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("status", statusView());
        model.addAttribute("studentCount", countActive("sys_student"));
        model.addAttribute("courseCount", countActive("sys_course"));
        model.addAttribute("enrollmentCount", countActive("sys_enrollment"));
        return "home";
    }

    private long countActive(String table) {
        try {
            Long n = jdbc.queryForObject("SELECT COUNT(*) FROM " + table + " WHERE deleted = 0", Long.class);
            return n == null ? 0L : n;
        } catch (Exception e) {
            return 0L;
        }
    }

    /** 与 /init/status 相同内容，页面与接口共用，避免两套口径。 */
    @GetMapping("/init/view")
    @ResponseBody
    public Result<Map<String, Object>> statusView() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("initState", status.getState().name());
        body.put("message", status.getMessage());
        List<String> tables = new java.util.ArrayList<>();
        boolean ok = status.getState() == InitStatusService.State.OK;
        if (ok) {
            for (String t : InitRunner.expectedTables()) {
                try {
                    tables.add(t + "=" + jdbc.queryForObject("SELECT COUNT(*) FROM " + t, Long.class));
                } catch (Exception e) {
                    tables.add(t + " 缺失");
                }
            }
        }
        body.put("tables", tables);
        body.put("allOk", ok && tables.stream().noneMatch(s -> s.contains("缺失")));
        return Result.ok(body);
    }
}
