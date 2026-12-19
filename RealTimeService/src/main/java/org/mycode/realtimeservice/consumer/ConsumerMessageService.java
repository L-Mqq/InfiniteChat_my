package org.mycode.realtimeservice.consumer;

import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;
import org.mycode.common.model.dto.MessageRequest;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class ConsumerMessageService {

    //订阅 kafka消息
    @KafkaListener(
            topics = "message-topic",
            groupId = "infinite-chat-push-group-0"
    )
    public void consume(String message){
        System.out.println("收到消息：" + message);

        MessageRequest messageRequest = JSONUtil.toBean(message);

        System.out.println("收到消息：" + messageRequest);



    }

}
