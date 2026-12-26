package org.mycode.userservice.model.vo;

import lombok.Data;

@Data
public class LoginAndRegisterResponse {
    private Long userId;

    private String email;

    private String nickname;

    private String avatar;

    private Integer gender;

    private String description;

    private String accessToken;

    private String refreshToken;

    private String nettyUri;

    //登录的时候返回时间戳
    private Long offlineTime;
}
