package edu.student.student.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

@TableName("sys_student")
public class Student {

    @TableId(type = IdType.AUTO)
    private Long id;

    @NotBlank(message = "学号不能为空")
    @Size(max = 20, message = "学号长度不能超过 20")
    @Pattern(regexp = "^[0-9A-Za-z_-]{4,20}$", message = "学号需为 4-20 位字母、数字、下划线或短横线")
    private String studentNo;

    @NotBlank(message = "姓名不能为空")
    @Size(max = 50, message = "姓名长度不能超过 50")
    private String name;

    @Size(max = 4, message = "性别长度不能超过 4")
    @Pattern(regexp = "^$|^(男|女)$", message = "性别仅支持男、女或留空")
    private String gender;

    @Size(max = 10, message = "年级长度不能超过 10")
    private String grade;

    @Size(max = 50, message = "专业长度不能超过 50")
    private String major;

    @Pattern(regexp = "^$|^1[3-9][0-9]{9}$", message = "联系电话需为 11 位有效手机号")
    private String phone;
    private LocalDateTime createTime;

    @TableLogic
    private Integer deleted;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getStudentNo() { return studentNo; }
    public void setStudentNo(String studentNo) { this.studentNo = studentNo; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }

    public String getGrade() { return grade; }
    public void setGrade(String grade) { this.grade = grade; }

    public String getMajor() { return major; }
    public void setMajor(String major) { this.major = major; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }

    public Integer getDeleted() { return deleted; }
    public void setDeleted(Integer deleted) { this.deleted = deleted; }
}
