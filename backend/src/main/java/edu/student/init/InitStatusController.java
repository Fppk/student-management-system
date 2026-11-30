package edu.student.init;

import edu.student.common.BizException;
import edu.student.common.Result;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 自检页 /init/status（第 1+4 章）。
 * 启动后可快速检查数据库连接、关键表与有效记录数、初始化状态及只读连接串。
 */
@RestController
@RequestMapping("/init")
public class InitStatusController {

    private final InitStatusService status;
    private final InitProperties props;
    private final JdbcTemplate jdbc;
    private final DataSource dataSource;

    public InitStatusController(InitStatusService status, InitProperties props, JdbcTemplate jdbc, DataSource dataSource) {
        this.status = status;
        this.props = props;
        this.jdbc = jdbc;
        this.dataSource = dataSource;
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
        body.put("jdbcUrl", readJdbcUrl());

        List<String> tableCheck = new ArrayList<>();
        if (status.getState() == InitStatusService.State.OK) {
            for (String t : InitRunner.expectedTables()) {
                try {
                    Long n = jdbc.queryForObject("SELECT COUNT(*) FROM " + t + " WHERE deleted = 0", Long.class);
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

    /** 元信息：运行环境基本信息（已脱敏，不暴露本机目录路径）。 */
    @GetMapping("/meta")
    public Result<Map<String, Object>> meta() {
        if (!props.isStatusPublic()) {
            throw new BizException(403, "当前环境已关闭状态自检接口");
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("os", System.getProperty("os.name"));
        m.put("javaVersion", System.getProperty("java.version"));
        return Result.ok(m);
    }

    private String readJdbcUrl() {
        try (Connection conn = dataSource.getConnection()) {
            return conn.getMetaData().getURL();
        } catch (Exception e) {
            return "unavailable";
        }
    }
}