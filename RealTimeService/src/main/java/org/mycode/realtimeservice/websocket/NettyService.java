package org.mycode.realtimeservice.websocket;

import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.codec.http.HttpServerCodec;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler;
import io.netty.handler.timeout.IdleStateHandler;
import io.netty.util.NettyRuntime;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.core.KafkaTemplate;

@Configuration
@RequiredArgsConstructor
public class NettyService {

    private final int port = 9101;

    private final NioEventLoopGroup bossGroup = new NioEventLoopGroup(1);

    private final NioEventLoopGroup workerGroup = new NioEventLoopGroup(NettyRuntime.availableProcessors() * 2);

    private final StringRedisTemplate stringRedisTemplate;

    private final KafkaTemplate<String,String> kafkaTemplate;

    //启动服务
    @PostConstruct
    public void start() throws InterruptedException{
        run();
    }

    private void run() throws InterruptedException {

        ServerBootstrap bootstrap = new ServerBootstrap();
        bootstrap.group(bossGroup,workerGroup)
                //指定channel的类型
                .channel(NioServerSocketChannel.class)
                //客户端连接
                .childHandler(new ChannelInitializer<SocketChannel>() {
                    //为每个客户端连接准备 Pipeline：添加处理器
                    @Override
                    protected void initChannel(SocketChannel channel) throws Exception {
                        ChannelPipeline pipeline = channel.pipeline();
                        //读取空闲时间 只检测读的时间 也就是客户端是否活跃
                        pipeline.addLast(new IdleStateHandler(600000,0,0));
                        //解析 http
                        pipeline.addLast(new HttpServerCodec());
                        //限制长度
                        pipeline.addLast(new HttpObjectAggregator(65536));
                        //给每个新连接的 Pipeline 加入 WebSocket 身份验证处理器
                        pipeline.addLast(new WebSocketAuthHeader(stringRedisTemplate));
                        //请求地址
                        pipeline.addLast(new WebSocketServerProtocolHandler("/ws/netty"));
                        //处理器
                        pipeline.addLast(new WebSocketHandler(kafkaTemplate,stringRedisTemplate));
                    }
                });

        bootstrap.bind(port).sync();

    }

    @PreDestroy
    public void destory(){
        bossGroup.shutdownGracefully();
        workerGroup.shutdownGracefully();
    }

}
