package org.mycode.realtimeservice.websocket;


import io.jsonwebtoken.Claims;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.handler.codec.http.FullHttpRequest;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.mycode.common.constant.CommonConstant;
import org.mycode.common.utils.JwtUtil;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.util.StringUtils;

@RequiredArgsConstructor
@Slf4j
//@RequiredArgsConstructor 会让 Lombok 为 final 字段生成一个构造方法
public class WebSocketAuthHeader extends ChannelInboundHandlerAdapter {

    @Resource
    private final StringRedisTemplate stringRedisTemplate;

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg)  {
        if (msg instanceof FullHttpRequest request){
            String authHeader = request.headers().get("Authorization");
            if (authHeader == null || authHeader.isEmpty()) {
                log.warn("WebSocket authentication rejected: missing Authorization header, channel={}", ctx.channel().id());
                ctx.close();
                return;
            }
            try {
                Claims claims = JwtUtil.parse(authHeader);
                if (claims == null) {
                    log.warn("WebSocket authentication rejected: JWT invalid or expired, channel={}", ctx.channel().id());
                    ctx.close();
                    return;
                }

                String userId = claims.getSubject();
                if (userId == null || userId.isEmpty()) {
                    log.warn("WebSocket authentication rejected: missing user ID, channel={}", ctx.channel().id());
                    ctx.close();
                    return;
                }

                String storedToken = stringRedisTemplate.opsForValue().get(CommonConstant.ACCESS_TOKEN_PREFIX + userId);
                    if (StringUtils.isEmpty(storedToken) || !authHeader.equals(storedToken)) {
                        log.warn("WebSocket authentication rejected: Redis token missing or different, channel={}, userId={}", ctx.channel().id(), userId);
                        ctx.close();
                        return;
                }

                // 3. 绑定用户与 channel
                ChannelManager.addUserChannel(userId, ctx.channel());
                ChannelManager.addChannelUser(userId, ctx.channel());
                log.info("WebSocket authentication passed, channel={}, userId={}", ctx.channel().id(), userId);
                ctx.fireChannelRead(msg);
            } catch (Exception e) {
                // Do not log the token or exception messages that may contain credentials.
                log.error("WebSocket authentication failed, channel={}, exceptionType={}", ctx.channel().id(), e.getClass().getName());
                ctx.close();
            }

        } else {
            ctx.fireChannelRead(msg);
        }
    }
}
