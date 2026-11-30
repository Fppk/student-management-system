package edu.student;

import edu.student.common.BizException;
import edu.student.course.entity.Course;
import edu.student.course.service.CourseService;
import edu.student.enrollment.entity.Enrollment;
import edu.student.enrollment.mapper.EnrollmentMapper;
import edu.student.enrollment.service.EnrollmentService;
import edu.student.student.entity.Student;
import edu.student.student.service.StudentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:crudtest;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "app.init.schema=true",
        "app.init.seed=true",
        "app.auth.enabled=false"
})
@ActiveProfiles("dev")
@AutoConfigureMockMvc
class ModuleCrudTest {

    @Autowired
    StudentService studentService;

    @Autowired
    CourseService courseService;

    @Autowired
    EnrollmentService enrollmentService;

    @Autowired
    EnrollmentMapper enrollmentMapper;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    MockMvc mockMvc;

    @Test
    void pagesRenderOk() throws Exception {
        for (String path : new String[]{"/", "/students", "/courses", "/enrollments", "/my", "/login", "/users"}) {
            mockMvc.perform(get(path)).andExpect(status().isOk());
        }
    }

    @Test
    void studentAndCoursePaginationWork() {
        var sPage = studentService.page(1, 5, null);
        assertEquals(5, sPage.getRecords().size());
        assertTrue(sPage.getTotal() >= 10);

        var sSearch = studentService.page(1, 10, "张三");
        assertEquals(1, sSearch.getTotal());

        var majors = studentService.listMajors();
        assertFalse(majors.isEmpty());
        String firstMajor = majors.get(0);
        var byMajor = studentService.page(1, 20, null, firstMajor);
        assertTrue(byMajor.getTotal() >= 1);
        assertTrue(byMajor.getRecords().stream().allMatch(s -> firstMajor.equals(s.getMajor())));

        var cPage = courseService.page(1, 3, null);
        assertEquals(3, cPage.getRecords().size());
        assertTrue(cPage.getTotal() >= 6);
    }

    @Test
    void studentCrudAndAccountSyncWork() {
        Student s = new Student();
        s.setStudentNo("2026990001");
        s.setName("测试同学");
        s.setMajor("软件工程");
        Student created = studentService.create(s);
        assertNotNull(created.getId());
        assertEquals("2026990001", jdbc.queryForObject(
                "SELECT username FROM sys_user WHERE student_id = ?", String.class, created.getId()));

        created.setStudentNo("2026990002");
        created.setMajor("计算机科学");
        Student updated = studentService.update(created.getId(), created);
        assertEquals("计算机科学", updated.getMajor());
        assertEquals("2026990002", jdbc.queryForObject(
                "SELECT username FROM sys_user WHERE student_id = ?", String.class, created.getId()));

        studentService.delete(created.getId());
        assertThrows(BizException.class, () -> studentService.getById(created.getId()));
        assertEquals(0, jdbc.queryForObject(
                "SELECT COUNT(*) FROM sys_user WHERE student_id = ?", Integer.class, created.getId()));

        // 删除后可重新创建同一学号（无幽灵冲突）
        Student recreated = new Student();
        recreated.setStudentNo("2026990002");
        recreated.setName("复用学号同学");
        Student again = studentService.create(recreated);
        assertNotNull(again.getId());
        studentService.delete(again.getId());
    }

    @Test
    void enrollmentCapacityDropReEnrollAndScoreWork() {
        Course c = new Course();
        c.setCourseCode("TEST901");
        c.setCourseName("容量测试课");
        c.setCapacity(1);
        Course savedCourse = courseService.create(c);
        assertEquals(0L, savedCourse.getEnrolledCount());

        Long s1 = studentService.page(1, 1, "2024002201").getRecords().get(0).getId();
        Long s2 = studentService.page(1, 1, "2024002202").getRecords().get(0).getId();

        Enrollment e1 = enrollmentService.enroll(s1, savedCourse.getId());
        assertNotNull(e1.getId());
        assertEquals("张三", e1.getStudentName());

        // 状态筛选：已选
        assertTrue(enrollmentService.page(1, 10, s1, savedCourse.getId(), "已选").getTotal() == 1);

        // 超容量应抛 BizException
        assertThrows(BizException.class, () -> enrollmentService.enroll(s2, savedCourse.getId()));

        // 成绩小数位数超过 2 位应返回 BizException
        assertThrows(BizException.class, () -> enrollmentService.updateScore(e1.getId(), new BigDecimal("88.123")));

        // 更新课程应返回最新 enrolledCount 且不允许缩容至小于已选人数
        savedCourse.setCourseName("容量测试课修订");
        Course updatedCourse = courseService.update(savedCourse.getId(), savedCourse);
        assertEquals(1L, updatedCourse.getEnrolledCount());

        // 未出成绩退课后允许同一学生重选，不撞唯一约束
        enrollmentService.drop(e1.getId());
        Enrollment e1Again = enrollmentService.enroll(s1, savedCourse.getId());
        assertNotNull(e1Again.getId());

        // 成绩校验（支持两位小数），出分后禁止退课
        assertThrows(BizException.class, () -> enrollmentService.updateScore(e1Again.getId(), new BigDecimal("101")));
        enrollmentService.updateScore(e1Again.getId(), new BigDecimal("88.25"));
        assertTrue(enrollmentService.page(1, 10, s1, savedCourse.getId(), "已修").getTotal() == 1);
        assertThrows(BizException.class, () -> enrollmentService.drop(e1Again.getId()));

        // 清理测试课程与选课记录
        enrollmentMapper.hardDeleteById(e1Again.getId());
        courseService.delete(savedCourse.getId());

        // 删除课程后可复用同一课程代码
        Course cAgain = new Course();
        cAgain.setCourseCode("TEST901");
        cAgain.setCourseName("复用代码课");
        cAgain.setCapacity(10);
        Course savedAgain = courseService.create(cAgain);
        assertNotNull(savedAgain.getId());
        courseService.delete(savedAgain.getId());
    }

    @Test
    void studentMajorFilterApiWorks() throws Exception {
        mockMvc.perform(get("/api/students/majors"))
                .andExpect(status().isOk());

        String firstMajor = studentService.listMajors().get(0);
        mockMvc.perform(get("/api/students").param("major", firstMajor))
                .andExpect(status().isOk());

        // 带前后空格的专业在创建时应被归一化，确保筛选可直接命中
        Student padded = new Student();
        padded.setStudentNo("2026990077");
        padded.setName("空格专业生");
        padded.setMajor("  边缘计算  ");
        Student saved = studentService.create(padded);
        assertEquals("边缘计算", saved.getMajor());
        assertEquals(1, studentService.page(1, 10, null, "边缘计算").getTotal());
        studentService.delete(saved.getId());
    }
}
