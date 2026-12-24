package org.mycode.offlinedataservice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.mycode.offlinedataservice.model.entity.Message;

@Mapper
public interface MessageMapper extends BaseMapper<Message> {
}