package org.mycode.userservice.controller;

import io.jsonwebtoken.Claims;
import io.micrometer.common.util.StringUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.mycode.common.utils.JwtUtil;
import org.mycode.common.common.ErrorCode;
import org.mycode.common.exception.ThrowUtils;
import org.mycode.userservice.model.dto.UpdateAvatarRequest;
import org.mycode.userservice.model.dto.UserLoginCodeRequest;
import org.mycode.userservice.model.dto.UserLoginPasswordRequest;
import org.mycode.userservice.model.dto.UserRegisterRequest;
import org.mycode.userservice.model.vo.LoginAndRegisterResponse;
import org.mycode.userservice.model.vo.TokenResponse;
import org.mycode.userservice.model.vo.UploadUrlResponse;
import  org.mycode.userservice.service.UserService;
import org.mycode.common.common.BaseResponse;
import org.mycode.common.common.ResultUtils;
import org.mycode.userservice.constant.UserConstant;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/user")
@Validated
public class UserController {

   @Autowired  //这个注解已经自动注入了
   private UserService userService;

//   发送验证码
    @GetMapping("/sendCaptcha")
    public BaseResponse<?> sendCaptcha(@RequestParam @NotBlank(message = "邮箱不能为空") @Email(message = "邮箱格式不正确") String targetEmail){
        userService.sendCaptcha(targetEmail);
        return ResultUtils.success(UserConstant.SEND_EMAIL_SUCCESS);
    }

//    注册
    @PostMapping("/register")
    public BaseResponse<LoginAndRegisterResponse> register(@RequestBody @Valid UserRegisterRequest userRegisterRequest){
        return ResultUtils.success (userService.register(userRegisterRequest));
    }

    @PostMapping("/login/password")
    public BaseResponse<LoginAndRegisterResponse> loginPassword(@RequestBody @Valid UserLoginPasswordRequest userLoginPasswordRequest){
        return ResultUtils.success(userService.loginPassword(userLoginPasswordRequest));
    }

    @PostMapping("/login/code")
    public BaseResponse<LoginAndRegisterResponse> loginCode(@RequestBody @Valid UserLoginCodeRequest userLoginCodeRequest){
        return ResultUtils.success(userService.loginCode(userLoginCodeRequest));
    }

    @GetMapping("/logout")
    public BaseResponse<Boolean> logout(HttpServletRequest request){
        String accessToken = request.getHeader("Access-Token");
        Claims acParse = JwtUtil.parse(accessToken);
        ThrowUtils.throwIf(acParse == null, ErrorCode.TOKEN_EXPIRED);
       return ResultUtils.success(userService.logout(acParse.getSubject()));
    }

    @PostMapping("/refresh")
    public BaseResponse<TokenResponse> refreshToken(HttpServletRequest request){
        String refreshToken = request.getHeader("Refresh-Token");
        ThrowUtils.throwIf(StringUtils.isBlank(refreshToken), ErrorCode.PARAMS_ERROR);
        return ResultUtils.success(userService.refreshToken(refreshToken));
    }

    //重新连接
    @GetMapping("/refresh/uri")
    public BaseResponse<String> refreshUri(@RequestParam Long userId) {
        return ResultUtils.success(userService.refreshUri(userId));
    }

    //上传文件
    @GetMapping("/uploadUrl")
    public BaseResponse<UploadUrlResponse> getUploadUrl(@RequestParam String fileName) {
        return ResultUtils.success(userService.uploadUrl(fileName));
    }

    //更新头像
    @PostMapping("/update/avatar")
    public BaseResponse<Boolean> updateAvatar(@RequestBody UpdateAvatarRequest updateAvatarRequest)  {
        return ResultUtils.success(userService.updateAvatar(updateAvatarRequest));
    }

    @GetMapping("/get/nickname")
    public Map<Long, String> getUserNickName(@RequestParam("sessionId")  Long sessionId) {
        return userService.getUserNickName(sessionId);
    }


}
