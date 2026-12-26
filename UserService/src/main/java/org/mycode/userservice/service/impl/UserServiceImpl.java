package org.mycode.userservice.service.impl;

import cn.hutool.core.lang.Snowflake;
import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import cn.hutool.core.bean.BeanUtil;
import io.jsonwebtoken.Claims;
import io.micrometer.common.util.StringUtils;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.mycode.common.constant.CommonConstant;
import org.mycode.common.constant.SessionTypeConstant;
import org.mycode.common.utils.JwtUtil;
import org.mycode.userservice.constant.UserConstant;
import org.mycode.userservice.loadbalancer.NettyServiceLocator;
import org.mycode.userservice.model.dto.UpdateAvatarRequest;
import org.mycode.userservice.model.dto.UserLoginCodeRequest;
import org.mycode.userservice.model.dto.UserLoginPasswordRequest;
import org.mycode.userservice.model.dto.UserRegisterRequest;
import org.mycode.userservice.model.entity.Session;
import org.mycode.userservice.model.entity.User;
import org.mycode.userservice.mapper.UserMapper;
import org.mycode.common.common.ErrorCode;
import org.mycode.common.exception.ThrowUtils;
import org.mycode.userservice.model.entity.UserSession;
import org.mycode.userservice.model.vo.LoginAndRegisterResponse;
import org.mycode.userservice.model.vo.TokenResponse;
import org.mycode.userservice.model.vo.UploadUrlResponse;
import org.mycode.userservice.service.SessionService;
import org.mycode.userservice.service.UserService;
import org.mycode.userservice.service.UserSessionService;
import org.mycode.userservice.utils.EmailUtil;
import org.mycode.userservice.utils.OssUtils;
import org.mycode.userservice.utils.RandomCodeUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
* @author WIND
* @description 针对表【user(用户表)】的数据库操作Service实现
* @createDate 2026-11-13 15:47:27
*/
@Service
@Slf4j
public class UserServiceImpl extends ServiceImpl<UserMapper, User>
    implements UserService {

    @Autowired
    private EmailUtil emailUtil;

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private NettyServiceLocator serviceInstanceUtil;

    @Resource
    private UserSessionService userSessionService;

    @Resource
    private SessionService sessionService;


    @Override
    public void sendCaptcha(String targetEmail){
        //判断五分钟内有没有生成验证码 不为空报错
        String existCode = stringRedisTemplate.opsForValue().get(targetEmail);
        ThrowUtils.throwIf(StringUtils.isNotBlank(existCode),ErrorCode.LOGIN_ERROR_CODE);
        //生成验证码
        String randomNum = RandomCodeUtil.getRandomCode();
        //发送验证码
        emailUtil.sendEmail(targetEmail,randomNum);
        //把验证码按照邮箱存在redis里面
        stringRedisTemplate.opsForValue().set(targetEmail,randomNum, UserConstant.CAPTCHA_EXPIRE_TIME, TimeUnit.MINUTES);
    }

    @Override
    public LoginAndRegisterResponse register(UserRegisterRequest userRegisterRequest) {
        String email = userRegisterRequest.getEmail();
        String password = userRegisterRequest.getPassword();
        String confirmPassword  = userRegisterRequest.getConfirmPassword();
        String code = userRegisterRequest.getCode();

        //邮箱是否存在
        ThrowUtils.throwIf(getUser(email)!=null,ErrorCode.USER_ALREADY_EXISTS);

        //密码是否一致
        ThrowUtils.throwIf((!password.equals(confirmPassword)),ErrorCode.LoginPasswordError);

        //验证码是否正确、有效
        String redisCode = stringRedisTemplate.opsForValue().get(email);
        ThrowUtils.throwIf(StringUtils.isBlank(redisCode) || !code.equals(redisCode),ErrorCode.LOGIN_ERROR_CODE);

        //密码加密
        String encryptedPassword = DigestUtils.md5DigestAsHex((UserConstant.PASSWORD_SALT + password).getBytes());

        //写入数据库
        LoginAndRegisterResponse loginAndRegisterResponse = new LoginAndRegisterResponse();
        Snowflake snowflake = IdUtil.getSnowflake(UserConstant.WORKER_ID,UserConstant.DATA_CENTER_ID);
        Long userId = snowflake.nextId();

        synchronized (email.intern()){
            User newUser = new User();
            newUser.setUserId(userId);
            newUser.setPassword(encryptedPassword);
            newUser.setNickname(userRegisterRequest.getNickname());
            newUser.setEmail(email);

            //写入数据库
            boolean saveUser = save(newUser);
            ThrowUtils.throwIf(!saveUser,ErrorCode.REGISTER_ERROR);
            //这里的user要从数据库拿 不能直接使用上面newUser 信息不全
            BeanUtil.copyProperties(getUser(email),loginAndRegisterResponse);
        }

        Long sessionId = snowflake.nextId();
        Session session = new Session();
        session.setSessionId(sessionId);
        session.setStatus(CommonConstant.SESSION_STATUS);
        session.setType(SessionTypeConstant.ROBOT_TYPE);
        ThrowUtils.throwIf(!sessionService.save(session), ErrorCode.SYSTEM_ERROR);

        // 创建用户会话（普通用户）
        UserSession userSessionUser = createUserSession(userId, sessionId, CommonConstant.USER_ROLE_NORMAL, CommonConstant.SESSION_STATUS);

        // 创建 AI 会话
        UserSession userSessionAI = createUserSession(CommonConstant.AI_ID, sessionId, CommonConstant.USER_ROLE_NORMAL, CommonConstant.SESSION_STATUS);

        // 放入列表
        List<UserSession> sessionList = Arrays.asList(userSessionUser, userSessionAI);

        // 批量保存
        ThrowUtils.throwIf(!userSessionService.saveBatch(sessionList), ErrorCode.SYSTEM_ERROR);


        stringRedisTemplate.delete(email);
        return createJWT(loginAndRegisterResponse);

    }

    public UserSession createUserSession(Long userId, Long sessionId, Integer role, Integer stats) {
        UserSession userSession = new UserSession();
        userSession.setUserId(userId);
        userSession.setSessionId(sessionId);
        userSession.setRole(role);
        userSession.setStatus(stats);
        return userSession;
    }


    @Override
    public LoginAndRegisterResponse loginPassword(UserLoginPasswordRequest userLoginPasswordRequest) {
        String email = userLoginPasswordRequest.getEmail();
        String password = userLoginPasswordRequest.getPassword();

        //判断用户是否存
        User user = getUser(email);
        ThrowUtils.throwIf(user == null ,ErrorCode.USER_NOT_EXISTS);

        //判断密码是否正确
        String encryptedCode = DigestUtils.md5DigestAsHex(((UserConstant.PASSWORD_SALT) + password).getBytes());
        ThrowUtils.throwIf(!encryptedCode.equals(user.getPassword()),ErrorCode.LOGIN_ERROR);

        LoginAndRegisterResponse loginAndRegisterResponse = new LoginAndRegisterResponse();
        BeanUtil.copyProperties(user,loginAndRegisterResponse);
        return createJWT(loginAndRegisterResponse);

    }

    @Override
    public LoginAndRegisterResponse loginCode(UserLoginCodeRequest userLoginCodeRequest) {
        String email = userLoginCodeRequest.getEmail();
        String code = userLoginCodeRequest.getCode();

        //判断用户是否存在
        User user = getUser(email);
        ThrowUtils.throwIf(user == null,ErrorCode.USER_NOT_EXISTS);

        //验证码是否正确
        String existCode = stringRedisTemplate.opsForValue().get(email);
        ThrowUtils.throwIf(StringUtils.isBlank(existCode)||!code.equals(existCode),ErrorCode.LOGIN_ERROR_CODE);

        stringRedisTemplate.delete(email);

        LoginAndRegisterResponse loginAndRegisterResponse = new LoginAndRegisterResponse();
        BeanUtil.copyProperties(user,loginAndRegisterResponse);
        return createJWT(loginAndRegisterResponse);


    }

    public User getUser(String email){
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("email",email);
        return this.getOne(queryWrapper);
    }

    public LoginAndRegisterResponse createJWT(LoginAndRegisterResponse loginAndRegisterResponse){
       String userId = loginAndRegisterResponse.getUserId().toString();
       String accessToken = JwtUtil.generate(userId, CommonConstant.ACCESS_TOKEN_EXPIRE_TIME,CommonConstant.ACCESS_TOKEN_UNIT);
       String refreshToken = JwtUtil.generate(userId,CommonConstant.REFRESH_TOKEN_EXPIRE_TIME,CommonConstant.REFRESH_TOKEN_UNIT);

       loginAndRegisterResponse.setAccessToken(accessToken);
       loginAndRegisterResponse.setRefreshToken(refreshToken);

        //把token存在redis里面！！
        stringRedisTemplate.opsForValue().set(CommonConstant.ACCESS_TOKEN_PREFIX + userId,accessToken,CommonConstant.ACCESS_TOKEN_EXPIRE_TIME,CommonConstant.ACCESS_TOKEN_UNIT);
        stringRedisTemplate.opsForValue().set(CommonConstant.REFRESH_TOKEN_PREFIX + userId,refreshToken,CommonConstant.REFRESH_TOKEN_EXPIRE_TIME,CommonConstant.REFRESH_TOKEN_UNIT);

        String nettyUri = serviceInstanceUtil.getServiceInstance(loginAndRegisterResponse.getUserId().toString());
        loginAndRegisterResponse.setNettyUri(nettyUri);

        // 获取并清除离线时间
        Long offlineTime = getAndClearOfflineTime(userId);
        loginAndRegisterResponse.setOfflineTime(offlineTime);

       return loginAndRegisterResponse;
    }

    private Long getAndClearOfflineTime(String userId) {
        String key = CommonConstant.OFFLINE_KEY_REDIS + userId;
        String value = stringRedisTemplate.opsForValue().getAndDelete(key);
        if (StringUtils.isNotBlank(value)) {
            log.info("用户 {} 上线，离线时间: {}", userId, value);
            return Long.parseLong(value);
        }
        // 新用户或首次登录，没有离线记录
        log.debug("用户 {} 无离线时间记录", userId);
        return null;
    }

    public boolean logout(String userId){
        stringRedisTemplate.delete(CommonConstant.ACCESS_TOKEN_PREFIX + userId);
        stringRedisTemplate.delete(CommonConstant.REFRESH_TOKEN_PREFIX + userId);
        return true;
    }

    public TokenResponse refreshToken(String refreshToken){

        //1.解析refreshToken
        Claims rfParse = JwtUtil.parse(refreshToken);
        ThrowUtils.throwIf(rfParse == null,ErrorCode.PARAMS_ERROR);

        //2.获取userid
        String userId = rfParse.getSubject();

        //3.和redis里面的token进行比对
        String redisRefreshToken = stringRedisTemplate.opsForValue().get(CommonConstant.REFRESH_TOKEN_PREFIX + userId);
        ThrowUtils.throwIf(!refreshToken.equals(redisRefreshToken),ErrorCode.PARAMS_ERROR);

        //4.通过则重新生成两个token
        String newAccessToken = JwtUtil.generate(userId,CommonConstant.ACCESS_TOKEN_EXPIRE_TIME,CommonConstant.ACCESS_TOKEN_UNIT);
        String newRefreshToken = JwtUtil.generate(userId,CommonConstant.REFRESH_TOKEN_EXPIRE_TIME,CommonConstant.REFRESH_TOKEN_UNIT);

        //5.更新redis里面的token
        stringRedisTemplate.opsForValue().set(CommonConstant.REFRESH_TOKEN_PREFIX + userId,newRefreshToken,CommonConstant.REFRESH_TOKEN_EXPIRE_TIME,CommonConstant.REFRESH_TOKEN_UNIT);

        //6.返回两个token
       return TokenResponse.builder().accessToken(newAccessToken).refreshToken(newRefreshToken).build();

    }

    @Override
    public String refreshUri(Long userId) {
        return serviceInstanceUtil.getServiceInstance(String.valueOf(userId));
    }


    @Resource
    private OssUtils ossUtils;

    @Override
    public UploadUrlResponse uploadUrl(String fileName) {
        UploadUrlResponse uploadUrlResponse = new UploadUrlResponse();
        uploadUrlResponse.setUploadUrl(ossUtils.uploadUrl(CommonConstant.BUCKET_NAME, fileName, CommonConstant.PICTURE_EXPIRE_TIME));
        uploadUrlResponse.setDownloadUrl(ossUtils.downUrl(CommonConstant.BUCKET_NAME, fileName));
        return uploadUrlResponse;
    }

    @Override
    public Boolean updateAvatar(UpdateAvatarRequest updateAvatarRequest) {
        User user = this.getById(updateAvatarRequest.getUserId());
        if (user == null) {
            return false;
        }
        user.setAvatar(updateAvatarRequest.getUri());
        return this.updateById(user);
    }

    @Override
    public Map<Long, String> getUserNickName(Long sessionId) {
        List<Long> userIds = userSessionService.getUserIdBySessionId(sessionId);
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.in("user_id", userIds);
        List<User> users = this.list(queryWrapper);
        return users.stream().collect(Collectors.toMap(User::getUserId, User::getNickname));
    }

}




