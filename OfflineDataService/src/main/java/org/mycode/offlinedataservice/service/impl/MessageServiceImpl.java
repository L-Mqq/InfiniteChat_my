package org.mycode.offlinedataservice.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.mycode.common.common.ErrorCode;
import org.mycode.common.exception.ThrowUtils;
import org.mycode.common.model.dto.MessageRequest;
import org.mycode.offlinedataservice.mapper.MessageMapper;
import org.mycode.offlinedataservice.model.entity.Message;
import org.mycode.offlinedataservice.service.MessageService;
import org.springframework.stereotype.Service;

@Service
public class MessageServiceImpl extends ServiceImpl<MessageMapper, Message> implements MessageService {

    @Override
    public void saveMessageToMySQL(MessageRequest messageRequest) {
        Message message = new Message();
        BeanUtil.copyProperties(messageRequest, message);
        message.setContent(messageRequest.getBody().getContent());
        message.setReplyId(messageRequest.getBody().getReplyId());
        ThrowUtils.throwIf(!this.save(message), ErrorCode.SYSTEM_ERROR);
    }
}
