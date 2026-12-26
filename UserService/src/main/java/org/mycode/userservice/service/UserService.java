package org.mycode.userservice.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.mycode.userservice.model.dto.UpdateAvatarRequest;
import org.mycode.userservice.model.dto.UserLoginCodeRequest;
import org.mycode.userservice.model.dto.UserLoginPasswordRequest;
import org.mycode.userservice.model.dto.UserRegisterRequest;
import org.mycode.userservice.model.entity.User;
import org.mycode.userservice.model.vo.LoginAndRegisterResponse;
import org.mycode.userservice.model.vo.TokenResponse;
import org.mycode.userservice.model.vo.UploadUrlResponse;

import java.util.Map;

/**
* @author WIND
* @description 针对表【user(用户表)】的数据库操作Service
* @createDate 2026-11-13 15:47:27
*/
public interface UserService extends IService<User> {

    void sendCaptcha(String targetEmail);

    LoginAndRegisterResponse register(UserRegisterRequest userRegisterRequest);

    LoginAndRegisterResponse loginPassword(UserLoginPasswordRequest userLoginPasswordRequest);

    LoginAndRegisterResponse loginCode(UserLoginCodeRequest userLoginCodeRequest);

    boolean logout(String userId);

    TokenResponse refreshToken(String refreshToken);

    String refreshUri(Long userId);

    UploadUrlResponse uploadUrl(String fileName) ;

    Boolean updateAvatar(UpdateAvatarRequest updateAvatarRequest);

    Map<Long, String> getUserNickName(Long sessionId);
}
