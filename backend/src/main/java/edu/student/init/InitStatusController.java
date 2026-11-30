package edu.student.init;

import edu.student.common.BizException;
import edu.student.common.Result;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 自检页 /init/status（第 1+4 章）。
 * 组员启动后浏览器打开就知道：数据库连没连上、表全不全、种子有没有、初始化成功否。
 * 数据库坏了也照样能返回（状态来自内存，不依赖库）。
 */
@RestController
@RequestMapping("/init")
public class InitStatusController {

    private final InitStatusService status;
    private final InitProperties props;
    private final JdbcTemplate jdbc;

    public InitStatusController(InitStatusService status, InitProperties props, JdbcTemplate jdbc) {
        this.status = status;
        this.props = props;
        this.jdbc = jdbc;
    }

    @GetMapping("/status")
    public Result<Map<String, Object>> status() {
        if (!props.isStatusPublic()) {
            throw new BizException(403, "当前环境已关闭状态自检接口");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("initState", status.getState().name());
        body.put("message", status.getMessage());
        body.put("costMs", status.getCostMs());
        body.put("finishedAt", status.getFinishedAt() == null ? null : status.getFinishedAt().toString());

        List<String> tableCheck = new ArrayList<>();
        if (status.getState() == InitStatusService.State.OK) {
            for (String t : InitRunner.expectedTables()) {
                try {
                    Long n = jdbc.queryForObject("SELECT COUNT(*) FROM " + t, Long.class);
                    tableCheck.add(t + "=" + n);
                } catch (Exception e) {
                    tableCheck.add(t + " 缺失: " + e.getMessage());
                }
            }
        }
        body.put("tables", tableCheck);
        body.put("allOk", status.getState() == InitStatusService.State.OK
                && tableCheck.stream().noneMatch(s -> s.contains("缺失")));
        return Result.ok(body);
    }

    /** 元信息：启动参数与环境（截图贴到群里，方便对照排查）。 */
    @GetMapping("/meta")
    public Result<Map<String, Object>> meta() {
        if (!props.isStatusPublic()) {
            throw new BizException(403, "当前环境已关闭状态自检接口");
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("os", System.getProperty("os.name"));
        m.put("javaVersion", System.getProperty("java.version"));
        m.put("javaHome", System.getProperty("java.home"));
        m.put("workingDir", System.getProperty("user.dir"));
        return Result.ok(m);
    }
}