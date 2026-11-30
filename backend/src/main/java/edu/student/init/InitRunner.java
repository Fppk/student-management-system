package edu.student.init;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.List;

/**
 * 启动初始化器（第 1 章 Runner + 第 2 章配置开关）。
 * 职责：启动时按顺序执行 schema.sql（建表，幂等）与 data.sql（种子，MERGE 幂等）。
 * 完成后由 {@link InitStatusService} 汇总状态，供 /init/status 查询。
 */
@Component
@Order(1)
public class InitRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(InitRunner.class);

    private final DataSource dataSource;
    private final InitProperties props;
    private final InitStatusService status;

    public InitRunner(DataSource dataSource, InitProperties props, InitStatusService status) {
        this.dataSource = dataSource;
        this.props = props;
        this.status = status;
    }

    @Override
    public void run(ApplicationArguments args) {
        long t0 = System.currentTimeMillis();
        try (Connection conn = dataSource.getConnection()) {
            if (props.isSchema()) {
                runScript(conn, "schema.sql");
                log.info("[init] schema.sql 执行完成");
            }
            if (props.isSeed()) {
                if (countRows(conn, "SELECT COUNT(*) FROM sys_student") == 0) {
                    runScript(conn, "data.sql");
                    log.info("[init] data.sql 初始种子导入完成");
                } else {
                    log.info("[init] 检测到已有业务数据，跳过 data.sql 以保留本地修改");
                }
            } else if (countRows(conn, "SELECT COUNT(*) FROM sys_user WHERE deleted = 0") == 0) {
                bootstrapProdAdmin(conn);
            }
            status.markOk(System.currentTimeMillis() - t0);
            log.info("[init] 初始化完成，耗时 {} ms。可访问 /init/status 查看", System.currentTimeMillis() - t0);
        } catch (Exception e) {
            status.markFail(e.getMessage());
            log.error("[init] 初始化失败：{}", e.getMessage(), e);
            // 初始化失败直接让应用启动失败：防止在“表没建好/数据没灌好”的状态下开发
            throw new IllegalStateException("初始化失败，应用终止启动。请查看 /init/status 或日志。原因：" + e.getMessage(), e);
        }
    }

    private long countRows(Connection conn, String sql) throws Exception {
        try (var st = conn.createStatement(); var rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getLong(1) : 0L;
        }
    }

    private void bootstrapProdAdmin(Connection conn) throws Exception {
        if (countRows(conn, "SELECT COUNT(*) FROM sys_user WHERE username = 'admin'") > 0) {
            return;
        }
        String envPwd = System.getenv("APP_ADMIN_PASSWORD");
        String password = (envPwd != null && !envPwd.isBlank()) ? envPwd.trim() : "admin123";
        try (var ps = conn.prepareStatement(
                "INSERT INTO sys_user (username, password, role, student_id) VALUES ('admin', ?, 'ROLE_ADMIN', NULL)")) {
            ps.setString(1, password);
            ps.executeUpdate();
        }
        log.warn("[init] prod 空库已自动初始化默认管理员账号 admin（建议通过 APP_ADMIN_PASSWORD 指定密码）");
    }

    private void runScript(Connection conn, String name) throws Exception {
        ClassPathResource res = new ClassPathResource(name);
        if (!res.exists()) {
            log.warn("[init] 资源不存在，跳过：{}", name);
            return;
        }
        // 用 ScriptUtils 执行，保持与 classpath 中文/编码一致
        ScriptUtils.executeSqlScript(conn, res);
    }

    /** 便于测试/状态页列出期望存在的表。 */
    public static List<String> expectedTables() {
        return List.of("sys_student", "sys_course", "sys_enrollment", "sys_user");
    }
}