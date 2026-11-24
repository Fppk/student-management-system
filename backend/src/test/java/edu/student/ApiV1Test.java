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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * V1 新增接口的集成测试：看板、成绩单、课程名单。
 * 使用 H2 内存库，不依赖本地 backend/db 文件。
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:api-v1;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "app.init.schema=true",
        "app.init.seed=true"
})
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Transactional
class ApiV1Test {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void prepareEnrollment() {
        jdbc.update("DELETE FROM sys_enrollment WHERE student_id = 1 AND course_id = 1");
        jdbc.update("INSERT INTO sys_enrollment(student_id, course_id, score, status) VALUES (1, 1, 88.5, '已修')");
    }

    @Test
    void dashboardOverview() throws Exception {
        mvc.perform(get("/api/stats/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.studentCount").value(10))
                .andExpect(jsonPath("$.data.courseCount").value(6))
                .andExpect(jsonPath("$.data.courseLoads.length()").value(6));
    }

    @Test
    void studentTranscript() throws Exception {
        mvc.perform(get("/api/students/1/transcript"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.studentNo").value("2024002201"))
                .andExpect(jsonPath("$.data.courses[0].courseCode").value("CS101"))
                .andExpect(jsonPath("$.data.gpa").isNumber());
    }

    @Test
    void courseRoster() throws Exception {
        mvc.perform(get("/api/courses/1/roster"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.students.length()").value(1))
                .andExpect(jsonPath("$.data.students[0].name").value("张三"));
    }

    @Test
    void analyticsOverview() throws Exception {
        mvc.perform(get("/api/analytics/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.scoredCount").value(1))
                .andExpect(jsonPath("$.data.studentRanks[0].name").value("张三"));
    }

    @Test
    void analyticsPageAndDeleteGuards() throws Exception {
        mvc.perform(get("/analytics")).andExpect(status().isOk());

        mvc.perform(delete("/api/students/1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        mvc.perform(delete("/api/courses/1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        mvc.perform(put("/api/courses/1")
                        .contentType("application/json")
                        .content("{\"courseCode\":\"CS101\",\"courseName\":\"程序设计基础\",\"capacity\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }
}
