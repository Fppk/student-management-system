package edu.student.student.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.student.student.entity.Student;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface StudentMapper extends BaseMapper<Student> {
}
