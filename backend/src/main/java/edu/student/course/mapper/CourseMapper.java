package edu.student.course.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.student.course.entity.Course;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface CourseMapper extends BaseMapper<Course> {

    /**
     * 无选课关联时采用物理删除，避免逻辑删除与 course_code 唯一约束冲突。
     */
    @Delete("DELETE FROM sys_course WHERE id = #{id}")
    int hardDeleteById(@Param("id") Long id);

    /**
     * 选课时加行锁，防止并发选课超出课程容量。
     */
    @Select("SELECT * FROM sys_course WHERE id = #{id} AND deleted = 0 FOR UPDATE")
    Course selectByIdForUpdate(@Param("id") Long id);
}
