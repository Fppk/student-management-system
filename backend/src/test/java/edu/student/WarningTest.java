package edu.student;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 学业预警集成测试：挂科（<60）门数达到阈值的学生进入预警名单。
 * 种子学生：1=张三(2024002201)、2=李四(2024002202)；种子课程：1=CS101、2=CS102、3=CS201。
 * 使用 H2 内存库，@Transactional 事务回滚，不影响其他测试。
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:warning;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "app.init.schema=true",
        "app.init.seed=true",
        "app.auth.enabled=false"
})
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Transactional
class WarningTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void seedScores() {
        jdbc.update("DELETE FROM sys_enrollment");
        // 张三：挂 2 门 + 过 1 门 → 默认阈值下预警
        jdbc.update("INSERT INTO sys_enrollment(student_id, course_id, score, status) VALUES (1, 1, 55, '已修')");
        jdbc.update("INSERT INTO sys_enrollment(student_id, course_id, score, status) VALUES (1, 2, 45, '已修')");
        jdbc.update("INSERT INTO sys_enrollment(student_id, course_id, score, status) VALUES (1, 3, 80, '已修')");
        // 李四：挂 1 门 + 1 门未录入 → 默认阈值下不预警（NULL 不算挂科）
        jdbc.update("INSERT INTO sys_enrollment(student_id, course_id, score, status) VALUES (2, 1, 50, '已修')");
        jdbc.update("INSERT INTO sys_enrollment(student_id, course_id, score, status) VALUES (2, 2, NULL, '已选')");
    }

    @Test
    void warningsPageRenders() throws Exception {
        mvc.perform(get("/warnings")).andExpect(status().isOk());
    }

    @Test
    void defaultThresholdFlagsStudentWithTwoFails() throws Exception {
        mvc.perform(get("/api/warnings/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.warnedCount").value(1))
                .andExpect(jsonPath("$.data.students[0].studentNo").value("2024002201"))
                .andExpect(jsonPath("$.data.students[0].scoredCount").value(3))
                .andExpect(jsonPath("$.data.students[0].failedCount").value(2))
                .andExpect(jsonPath("$.data.students[0].averageScore").value(60.0))
                .andExpect(jsonPath("$.data.students[0].failedCourses.length()").value(2))
                .andExpect(jsonPath("$.data.students[0].failedCourses[0].courseCode").value("CS102"))
                .andExpect(jsonPath("$.data.students[0].failedCourses[0].score").value(45))
                .andExpect(jsonPath("$.data.students[0].failedCourses[1].courseCode").value("CS101"));
    }

    @Test
    void thresholdIsConfigurable() throws Exception {
        // 阈值 3：无人预警
        mvc.perform(get("/api/warnings/overview?minFails=3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.warnedCount").value(0));

        // 阈值 1：张三 + 李四都进入名单
        mvc.perform(get("/api/warnings/overview?minFails=1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.warnedCount").value(2))
                .andExpect(jsonPath("$.data.students[0].studentNo").value("2024002201"))
                .andExpect(jsonPath("$.data.students[1].studentNo").value("2024002202"));
    }

    @Test
    void invalidThresholdRejected() throws Exception {
        mvc.perform(get("/api/warnings/overview?minFails=0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }
}
