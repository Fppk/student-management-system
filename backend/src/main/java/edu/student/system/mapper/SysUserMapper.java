package edu.student.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.student.system.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {
}
