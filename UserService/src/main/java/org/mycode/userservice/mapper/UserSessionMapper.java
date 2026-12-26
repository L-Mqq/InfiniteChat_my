package org.mycode.userservice.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.mycode.userservice.model.entity.UserSession;

@Mapper
public interface UserSessionMapper extends BaseMapper<UserSession> {
}
