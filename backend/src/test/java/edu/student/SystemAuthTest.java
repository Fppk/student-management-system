package edu.student;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:auth;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "app.init.schema=true",
        "app.init.seed=true"
})
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class SystemAuthTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    private String loginAs(String username, String password) throws Exception {
        MvcResult res = mvc.perform(post("/api/auth/login")
                        .contentType("application/json")
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String body = res.getResponse().getContentAsString();
        return body.replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");
    }

    @Test
    void pagesRender() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk());
        mvc.perform(get("/my")).andExpect(status().isOk());
        mvc.perform(get("/users")).andExpect(status().isOk());
        mvc.perform(get("/init/view")).andExpect(status().isNotFound());
    }

    @Test
    void allSeededStudentsCanLogin() throws Exception {
        String warnedToken = loginAs("2024002203", "student123");
        mvc.perform(get("/api/my/transcript").header("Authorization", "Bearer " + warnedToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.studentNo").value("2024002203"));
    }

    @Test
    void unauthenticatedRequestsReturn401() throws Exception {
        for (String uri : new String[]{"/api/auth/me", "/api/users", "/api/students", "/api/stats/overview", "/api/my/transcript"}) {
            mvc.perform(get(uri))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value(401));
        }
    }

    @Test
    void studentRbacAndPortalIsolationWork() throws Exception {
        String token = loginAs("2024002201", "student123");

        // 本人接口正常
        mvc.perform(get("/api/my/transcript").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.studentNo").value("2024002201"));
        mvc.perform(get("/api/my/enrollments").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mvc.perform(get("/api/courses").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        // 垂直越权全部拦截 403
        for (String uri : new String[]{
                "/api/stats/overview",
                "/api/analytics/overview",
                "/api/warnings/overview",
                "/api/users",
                "/api/students",
                "/api/courses/1/roster"
        }) {
            mvc.perform(get(uri).header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value(403));
        }
        mvc.perform(put("/api/enrollments/1/score")
                        .header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .content("{\"score\":100}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/courses")
                        .header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .content("{\"courseCode\":\"X999\",\"courseName\":\"越权课\",\"capacity\":10}"))
                .andExpect(status().isForbidden());

        // 水平越权全部拦截 403
        mvc.perform(get("/api/students/2/transcript").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/enrollments?studentId=2").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/enrollments")
                        .header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .content("{\"studentId\":2,\"courseId\":6}"))
                .andExpect(status().isForbidden());
        Long otherEnrollId = jdbc.queryForObject(
                "SELECT id FROM sys_enrollment WHERE student_id = 2 LIMIT 1", Long.class);
        mvc.perform(delete("/api/enrollments/" + otherEnrollId).header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        // 本人已出分课程禁止退课（400）
        Long myScoredId = jdbc.queryForObject(
                "SELECT id FROM sys_enrollment WHERE student_id = 1 AND score IS NOT NULL LIMIT 1", Long.class);
        mvc.perform(delete("/api/my/enrollments/" + myScoredId).header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        // 本人选课与未出分退课正常
        MvcResult enrollRes = mvc.perform(post("/api/my/enrollments")
                        .header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .content("{\"courseId\":6}"))
                .andExpect(status().isOk())
                .andReturn();
        String newId = enrollRes.getResponse().getContentAsString().replaceAll(".*\"id\":(\\d+).*", "$1");
        mvc.perform(delete("/api/my/enrollments/" + newId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void teacherRbacBoundariesWork() throws Exception {
        String token = loginAs("teacher", "teacher123");

        // 教师允许查看管理统计、名单和录分
        mvc.perform(get("/api/stats/overview").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
        mvc.perform(get("/api/students").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
        mvc.perform(get("/api/courses/1/roster").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
        mvc.perform(get("/api/enrollments?status=已选").header("Authorization", "Bearer " + token)).andExpect(status().isOk());

        Long unscoredId = jdbc.queryForObject(
                "SELECT id FROM sys_enrollment WHERE score IS NULL LIMIT 1", Long.class);
        mvc.perform(put("/api/enrollments/" + unscoredId + "/score")
                        .header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .content("{\"score\":85.5}"))
                .andExpect(status().isOk());
        // 恢复原状态避免影响其他测试
        jdbc.update("UPDATE sys_enrollment SET score = NULL, status = '已选' WHERE id = ?", unscoredId);

        // 教师禁止访问系统账号与增删学生/课程/退课
        mvc.perform(get("/api/users").header("Authorization", "Bearer " + token)).andExpect(status().isForbidden());
        mvc.perform(delete("/api/students/10").header("Authorization", "Bearer " + token)).andExpect(status().isForbidden());
        mvc.perform(post("/api/courses")
                        .header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .content("{\"courseCode\":\"T999\",\"courseName\":\"禁建\",\"capacity\":10}"))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/enrollments/" + unscoredId).header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminLoginUsersAndLogoutFlow() throws Exception {
        mvc.perform(post("/api/auth/login")
                        .contentType("application/json")
                        .content("{\"username\":\"admin\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));

        String token = loginAs("admin", "admin123");

        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("admin"));

        mvc.perform(get("/api/users").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(12))
                .andExpect(content().string(not(containsString("admin123"))));

        // 超长/非法参数应返回 400 而非 500，分页越界应自动夹紧
        mvc.perform(post("/api/students")
                        .header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .content("{\"studentNo\":\"2026880001\",\"name\":\"验证同学\",\"gender\":\"未知\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        mvc.perform(get("/api/students?page=-5&size=-1").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.size").value(1))
                .andExpect(jsonPath("$.data.current").value(1));

        // 管理员新建学生自动开通登录账号；修改学号同步在线会话；删除学生立即注销在线 Token
        MvcResult createdRes = mvc.perform(post("/api/students")
                        .header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .content("{\"studentNo\":\"2026880099\",\"name\":\"生命周期同学\",\"major\":\"软件工程\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String studentId = createdRes.getResponse().getContentAsString().replaceAll(".*\"id\":(\\d+).*", "$1");
        String studentToken = loginAs("2026880099", "student123");

        mvc.perform(put("/api/students/" + studentId)
                        .header("Authorization", "Bearer " + token)
                        .contentType("application/json")
                        .content("{\"studentNo\":\"2026880100\",\"name\":\"生命周期同学\",\"major\":\"软件工程\"}"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("2026880100"));

        mvc.perform(delete("/api/students/" + studentId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isUnauthorized());

        mvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }
}
