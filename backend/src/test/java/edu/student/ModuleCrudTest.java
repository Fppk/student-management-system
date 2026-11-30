package edu.student;

import edu.student.common.BizException;
import edu.student.course.entity.Course;
import edu.student.course.service.CourseService;
import edu.student.enrollment.entity.Enrollment;
import edu.student.enrollment.service.EnrollmentService;
import edu.student.student.entity.Student;
import edu.student.student.service.StudentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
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
        "app.init.seed=true"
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
    MockMvc mockMvc;

    @Test
    void pagesRenderOk() throws Exception {
        for (String path : new String[]{"/", "/students", "/courses", "/enrollments"}) {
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
    void studentCrudWorks() {
        Student s = new Student();
        s.setStudentNo("2026990001");
        s.setName("测试同学");
        s.setMajor("软件工程");
        Student created = studentService.create(s);
        assertNotNull(created.getId());

        created.setMajor("计算机科学");
        Student updated = studentService.update(created.getId(), created);
        assertEquals("计算机科学", updated.getMajor());

        studentService.delete(created.getId());
        assertThrows(BizException.class, () -> studentService.getById(created.getId()));

        // 删除后可重新创建同一学号（无幽灵冲突）
        Student recreated = new Student();
        recreated.setStudentNo("2026990001");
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

        Long s1 = studentService.page(1, 1, "2024002201").getRecords().get(0).getId();
        Long s2 = studentService.page(1, 1, "2024002202").getRecords().get(0).getId();

        Enrollment e1 = enrollmentService.enroll(s1, savedCourse.getId());
        assertNotNull(e1.getId());
        assertEquals("张三", e1.getStudentName());

        // 超容量应抛 BizException
        assertThrows(BizException.class, () -> enrollmentService.enroll(s2, savedCourse.getId()));

        // 成绩校验（支持两位小数）
        assertThrows(BizException.class, () -> enrollmentService.updateScore(e1.getId(), new BigDecimal("101")));
        enrollmentService.updateScore(e1.getId(), new BigDecimal("88.25"));

        // 退课后允许同一学生重选，不撞唯一约束
        enrollmentService.drop(e1.getId());
        Enrollment e1Again = enrollmentService.enroll(s1, savedCourse.getId());
        assertNotNull(e1Again.getId());

        enrollmentService.drop(e1Again.getId());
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
