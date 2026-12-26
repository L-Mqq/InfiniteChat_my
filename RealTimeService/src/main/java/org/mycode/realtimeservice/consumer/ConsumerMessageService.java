package org.mycode.realtimeservice.consumer;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.json.JSONUtil;
import io.netty.channel.ChannelFutureListener;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.mycode.common.constant.CommonConstant;
import org.mycode.common.constant.SessionTypeConstant;
import org.mycode.common.model.dto.MessageBody;
import org.mycode.common.model.dto.MessageRequest;
import org.mycode.common.model.vo.MessageResponse;
import org.mycode.common.utils.FormatDateUtil;
import org.mycode.realtimeservice.client.AiServiceClient;
import org.mycode.realtimeservice.utils.SnowflakeDynamicUtil;
import org.mycode.realtimeservice.websocket.ChannelManager;
import org.springframework.beans.BeanUtils;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.mycode.realtimeservice.client.UserServiceClient;
import org.mycode.common.model.dto.ChatRequest;

import io.netty.channel.Channel;

import java.util.List;

@Service
@Slf4j
public class ConsumerMessageService {

    @Resource
    private UserServiceClient userServiceClient;

    @Resource
    private AiServiceClient aiServiceClient;

    @Resource
    private KafkaTemplate<String, String> kafkaTemplate;

    //订阅 kafka消息
    @KafkaListener(
            topics = "message-topic",
            groupId = "infinite-chat-push-group-0"
    )
    public void consume(String message){
        //接收消息 判断群聊还是单聊 调用各自的函数
        System.out.println("收到消息：" + message);

        MessageRequest messageRequest = JSONUtil.toBean(message,MessageRequest.class);

        System.out.println("收到消息：" + messageRequest);

        if (messageRequest.getSessionType() == SessionTypeConstant.SIGNAL_TYPE){
                signalMessage(messageRequest);
        }else if (messageRequest.getSessionType() == SessionTypeConstant.GROUP_TYPE){
                groupMessage(messageRequest);
        }else if (messageRequest.getSessionType() == SessionTypeConstant.ROBOT_TYPE) {
            aiSignalMessage(messageRequest);
        }
    }


    public void aiSignalMessage(MessageRequest messageRequest) {
        MessageResponse messageResponse = createMessageResponse(messageRequest);
        messageResponse.setMessageId(SnowflakeDynamicUtil.nextId());
        // 获取 AI 回复
        ChatRequest chatRequest = new ChatRequest();
        chatRequest.setPrompt(messageRequest.getBody().getContent());
        chatRequest.setSessionId(messageRequest.getSessionId());
        chatRequest.setUserId(messageRequest.getSenderId());
        String chat = aiServiceClient.chat(chatRequest);


        MessageBody messageBody = messageResponse.getBody();
        messageBody.setContent(chat);
        messageResponse.setBody(messageBody);
        messageResponse.setSenderId(CommonConstant.AI_ID);

        pushMessageToUser(messageResponse, chatRequest.getUserId());
        BeanUtil.copyProperties(messageResponse,messageRequest);

        //存储topic
        kafkaTemplate.send(CommonConstant.KAFKA_MESSAGE_TOPIC_STORE, JSONUtil.toJsonStr(messageRequest)).whenComplete((success, failure) -> {
            if (failure != null) {
                // 生产者生产失败
                System.err.println("生产者生产失败: " + failure.getMessage());
                // 记录日志、告警、补偿等
            } else {
                // 生产者生产成功
                System.out.println("生产者生产成功，offset: " + success.getRecordMetadata().offset());
            }
        });
    }

    //单聊
    public void signalMessage(MessageRequest messageRequest){
        //整理消息 为响应格式
        MessageResponse messageResponse = createMessageResponse(messageRequest);
        //把消息发给发送者
        pushMessageToUser(messageResponse,messageRequest.getSenderId());
        //把消息发给接收者
        pushMessageToUser(messageResponse,messageRequest.getReceiverId());
    }

    //群聊
    public void groupMessage(MessageRequest messageRequest){
        List<Long> receiveUserIds = userServiceClient.getUserIdBySessionId(messageRequest.getSessionId());
        MessageResponse messageResponse = createMessageResponse(messageRequest);
        for (Long receiveUserId : receiveUserIds) {
            pushMessageToUser(messageResponse, receiveUserId);
        }
    }

    public MessageResponse createMessageResponse(MessageRequest messageRequest){
        //把信息转为 响应的格式
        MessageResponse messageResponse = new MessageResponse();

        BeanUtils.copyProperties(messageRequest,messageResponse);

        messageResponse.setCreatedTime(FormatDateUtil.formatDate(messageRequest.getCreatedTime()));

        return messageResponse;
    }


    //发送信息给使用者
    public void pushMessageToUser(MessageResponse messageResponse,Long recievedId){
        //拿到目标用户的id 和消息
        //找到对应用户的channel
        Channel channel = ChannelManager.getChannelByUserId(recievedId.toString());
        //判断channel是否存在
        if (channel != null){
            //把消息转为json格式
            //把这个json格式的消息放入文本帧
            TextWebSocketFrame frame = new TextWebSocketFrame(JSONUtil.toJsonStr(messageResponse));
            //通过channel把消息发送给对应的用户
            //异步监听发送结果 判断成功还是失败
            channel.writeAndFlush(frame).addListener((ChannelFutureListener)future -> {
                if (future.isSuccess()){
                    log.info("消息发送成功: {}", messageResponse);
                }else {
                    log.info(
                            "消息发送失败: {}",
                            future.cause() != null
                                    ? future.cause().getMessage()
                                    : "未知错误"
                    );
                }
            });
        }else {
            log.info("channel 不存在");
        }

    }
}

