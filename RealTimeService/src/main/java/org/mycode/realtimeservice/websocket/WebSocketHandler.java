package org.mycode.realtimeservice.websocket;

import cn.hutool.json.JSONUtil;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import io.netty.handler.codec.http.websocketx.WebSocketFrame;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler;
import io.netty.handler.timeout.IdleStateEvent;
import io.netty.handler.timeout.IdleStateHandler;
import jakarta.annotation.Resource;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.mycode.common.constant.CommonConstant;
import org.mycode.common.model.dto.MessageRequest;
import org.mycode.realtimeservice.utils.SnowflakeDynamicUtil;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.Date;

@Slf4j
@AllArgsConstructor
public class WebSocketHandler  extends SimpleChannelInboundHandler<TextWebSocketFrame> {

    private final KafkaTemplate<String,String> kafkaTemplate;

    private final StringRedisTemplate stringRedisTemplate;

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, TextWebSocketFrame textWebSocketFrame) throws Exception {
        //获取对应的管道和发来的信息
        Channel channel = ctx.channel();
        String msg = textWebSocketFrame.text();


        try {
            //判断是不是心跳
            if (WebSocketConstant.HEARTBEAT_PING.equals(msg)){
                if (channel.isActive()){
                    //channel 活跃 进行心跳回应
                    log.info("WebSocket heartbeat received, replying pong, channel={}", channel.id());
                    channel.writeAndFlush(new TextWebSocketFrame(WebSocketConstant.HEARTBEAT_PONG) {
                    });
                }
            }else {
                //业务处理
                sendMessageKafka(channel,msg);
            }

        }catch (Exception e){
            log.error("WebSocket message processing failed, closing channel={}", channel.id(), e);
            clearChannel(channel);
        }
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        log.error("Exception caught in channel pipeline", cause);
        ctx.close();
    }

        //kafka进行信息的分拣
    public void sendMessageKafka(Channel channel,String messsage){
        //把消息json转为java对象
        MessageRequest messageRequest = JSONUtil.toBean(messsage,MessageRequest.class);
        //设置消息id
        messageRequest.setMessageId(SnowflakeDynamicUtil.nextId());
        //设置时间
        messageRequest.setCreatedTime(new Date());

        //存储主题 保存到数据库
        kafkaTemplate.send(CommonConstant.KAFKA_MESSAGE_TOPIC_STORE,
                JSONUtil.toJsonStr(messageRequest))
                .whenComplete((success,failure) -> {
            if (failure != null){
                System.err.println(
                        "生产者生产失败: " + failure.getMessage()
                );
            }else {
                System.out.println(
                        "生产者生产成功，offset: "
                                + success.getRecordMetadata().offset()
                );
            }
        });

        //推送主题 找到目标对象的连接并发送
        kafkaTemplate.send(CommonConstant.KAFKA_MESSAGE_TOPIC_PUSH,
                messageRequest.getMessageId().toString(),
                JSONUtil.toJsonStr(messageRequest)).whenComplete((success,failure)-> {
            if (failure != null) {
                System.err.println(
                        "生产者生产失败: " + failure.getMessage()
                );
            } else {
                System.out.println(
                        "生产者生产成功，offset: "
                                + success.getRecordMetadata().offset()
                );
            }
        });
    }

    //处理连接超时的问题
    // IdleStateEvent空闲状态事件 连接空闲超过一定时间就会发送信息 调用或这个函数
    public void userEventTriggered(ChannelHandlerContext ctx, Object evt){
        if (evt instanceof WebSocketServerProtocolHandler.HandshakeComplete) {
            log.info("WebSocket handshake completed, channel={}", ctx.channel().id());
        }
        if (evt instanceof IdleStateEvent event){
            switch (event.state()) {
                case READER_IDLE:
                    log.warn("读空闲超时：60 秒未收到数据，关闭连接，channel={}", ctx.channel().id());
                    clearChannel(ctx.channel());
                    ctx.close();
                    break;
                case WRITER_IDLE:
                    log.error("写空闲超时");
                    break;
                case ALL_IDLE:
                    log.error("读写空闲超时");
                    break;
            }
        } else {
            ctx.fireUserEventTriggered(evt);
        }
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {
        super.channelActive(ctx);
        System.out.println("channel active");
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        super.channelInactive(ctx);
        System.out.println("channel inActive");
    }

    @Override
    public void handlerAdded(ChannelHandlerContext ctx) throws Exception {
        super.handlerAdded(ctx);
        System.out.println("handler added");
    }

    @Override
    public void handlerRemoved(ChannelHandlerContext ctx) throws Exception {
        clearChannel(ctx.channel());
        super.handlerRemoved(ctx);
        System.out.println("handler removed");
    }

    //清除channel
    public void clearChannel(Channel channel){
        if (channel == null){
            return;
        }

        String userId = ChannelManager.getUserIdByChannel(channel);

        try {
            if (userId != null){
                ChannelManager.removeUserChannel(userId);
                //离线时记录时间
                saveOfflineTime(userId);
            }

            ChannelManager.removeChannelUser(channel);

        }catch (Exception e){
            log.error(
                    "clearChannel failed for channel: {}, userId: {}",
                    channel.id(), userId, e
            );
        }finally {
            if (channel.isActive()) {
                channel.close();
            }
        }
    }

    /**
     * 记录用户离线时间到 Redis
     * <p>
     * Key: user:{userId}:offline
     * Value: 时间戳
     */
    private void saveOfflineTime(String userId) {
        String key = CommonConstant.OFFLINE_KEY_REDIS + userId;
        String timestamp = String.valueOf(System.currentTimeMillis());
        stringRedisTemplate.opsForValue().set(key, timestamp);
        log.debug("记录用户离线时间: userId={}, timestamp={}", userId, timestamp);
    }

}
