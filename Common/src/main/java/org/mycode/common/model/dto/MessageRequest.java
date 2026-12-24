package org.mycode.common.model.dto;


import lombok.Data;

import java.util.Date;

@Data
public class MessageRequest {


    private Long sessionId;


    private Long receiverId;


    private Long senderId;

    //消息类型 文本还是图片
    private Integer type;


    //消息类型 群聊还是单聊
    private Integer sessionType;


    private Date createdTime;


    private Long messageId;

    private MessageBody body;


    private String clientMessageId;



}
