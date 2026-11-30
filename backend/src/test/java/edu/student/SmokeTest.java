package edu.student;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 冒烟测试（CI 闸 2）：用提交的 schema.sql + data.sql 在 H2 内存库中建库，
 * 断言初始化成功、表齐全、种子数据存在。不依赖任何外部服务与本地文件。
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:smoke;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "app.init.schema=true",
        "app.init.seed=true"
})
@ActiveProfiles("dev")
class SmokeTest {

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void schemaAndSeedApplied() {
        assertEquals(10, count("sys_student"), "学生表应有 10 条种子");
        assertEquals(6, count("sys_course"), "课程表应有 6 条种子");
        assertEquals(12, count("sys_user"), "用户表应有 12 条种子");
        assertTrue(count("sys_enrollment") >= 10, "选课表应有演示种子");
    }

    @Test
    void tablesExist() {
        for (String t : new String[]{"sys_student", "sys_course", "sys_enrollment", "sys_user"}) {
            assertTrue(tableExists(t), "缺少表：" + t);
        }
    }

    @Test
    void seedIsIdempotentOnRerun() throws java.sql.SQLException {
        // data.sql 是 MERGE，重复执行不应增加行数
        try (java.sql.Connection conn = jdbc.getDataSource().getConnection()) {
            org.springframework.jdbc.datasource.init.ScriptUtils.executeSqlScript(
                    conn, new org.springframework.core.io.ClassPathResource("data.sql"));
        }
        assertEquals(10, count("sys_student"), "重复执行 data.sql 不应新增学生");
    }

    private int count(String table) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
        return n == null ? 0 : n;
    }

    private boolean tableExists(String t) {
        Integer n = jdbc.queryForObject(
                "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE LOWER(TABLE_NAME)=LOWER(?)",
                Integer.class, t);
        return n != null && n > 0;
    }
}