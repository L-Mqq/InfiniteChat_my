package org.mycode.userservice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.mycode.userservice.model.entity.Session;

@Mapper
public interface SessionMapper extends BaseMapper<Session> {
}