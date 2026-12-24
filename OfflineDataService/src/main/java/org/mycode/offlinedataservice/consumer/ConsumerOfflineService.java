package org.mycode.offlinedataservice.consumer;

import cn.hutool.json.JSONUtil;
import jakarta.annotation.Resource;
import org.mycode.common.model.dto.MessageRequest;
import org.mycode.offlinedataservice.service.MessageService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class ConsumerOfflineService {


    @Resource
    private MessageService messageService;

    //订阅信息
    @KafkaListener(topics = "store-topic",groupId = "infinite-chat-store-group")

    public void conusme(String message){
        System.out.println("Consumed message store: " + message);
        MessageRequest messageRequest = JSONUtil.toBean(message, MessageRequest.class);
        messageService.saveMessageToMySQL(messageRequest);
        System.out.println(messageRequest);

    }
}
