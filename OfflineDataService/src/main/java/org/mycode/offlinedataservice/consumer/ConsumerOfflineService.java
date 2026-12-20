package org.mycode.offlinedataservice.consumer;

import cn.hutool.json.JSONUtil;
import org.mycode.common.model.dto.MessageRequest;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class ConsumerOfflineService {

    //订阅信息
    @KafkaListener(topics = "store-topic",groupId = "infinite-chat-store-group")

    public void conusme(String message){
        //获取消息
        System.out.println(message);
        //转为java对象
        MessageRequest messageRequest = JSONUtil.toBean(message, MessageRequest.class);
        //打印消息
        System.out.println(messageRequest);

    }
}
