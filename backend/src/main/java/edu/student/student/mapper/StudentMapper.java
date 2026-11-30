package edu.student.student.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.student.student.entity.Student;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface StudentMapper extends BaseMapper<Student> {

    /**
     * 无选课关联时采用物理删除，避免逻辑删除与 student_no 唯一约束冲突导致“幽灵学号”不可复用。
     */
    @Delete("DELETE FROM sys_student WHERE id = #{id}")
    int hardDeleteById(@Param("id") Long id);
}
