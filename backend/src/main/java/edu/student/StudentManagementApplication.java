package edu.student;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 主启动类（第 1 章：@SpringBootApplication 复合注解 = 配置类 + 自动配置 + 组件扫描）。
 * 包扫描根为 edu.student，所有模块（student/course/enrollment/system/init）均在其子包下。
 */
@SpringBootApplication
@MapperScan("edu.student.**.mapper")
public class StudentManagementApplication {
    public static void main(String[] args) {
        SpringApplication.run(StudentManagementApplication.class, args);
    }
}