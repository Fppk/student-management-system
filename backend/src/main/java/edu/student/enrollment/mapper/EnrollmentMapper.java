package edu.student.enrollment.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.student.enrollment.entity.Enrollment;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface EnrollmentMapper extends BaseMapper<Enrollment> {

    /**
     * 退课采用物理删除，避免与 sys_enrollment(student_id, course_id) 唯一约束冲突。
     */
    @Delete("DELETE FROM sys_enrollment WHERE id = #{id}")
    int hardDeleteById(@Param("id") Long id);
}
