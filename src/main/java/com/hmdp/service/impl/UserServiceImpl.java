package com.hmdp.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.lang.UUID;
import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hmdp.dto.LoginFormDTO;
import com.hmdp.dto.Result;
import com.hmdp.dto.UserDTO;
import com.hmdp.entity.User;
import com.hmdp.entity.UserInfo;
import com.hmdp.mapper.UserMapper;
import com.hmdp.service.IUserService;
import com.hmdp.utils.RegexUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpSession;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static com.hmdp.utils.RedisConstants.*;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements IUserService {

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Override
    public Result sendCode(String phone, HttpSession session) {
        if (RegexUtils.isPhoneInvalid(phone)) {
            return Result.fail("手机号无效");
        }
        String code = RandomUtil.randomNumbers(6);
        //将验证码存入redis中, 并设置过期时间
        stringRedisTemplate.opsForValue().set(LOGIN_CODE_KEY + phone, code, LOGIN_CODE_TTL, TimeUnit.MINUTES);
        log.debug("已发送验证码：" + code);
        return Result.ok();
    }

    @Override
    public Result login(LoginFormDTO loginForm, HttpSession session) {
        //校验手机号与验证码
        if (RegexUtils.isPhoneInvalid(loginForm.getPhone())) {
            return Result.fail("手机号无效");
        }
        if (RegexUtils.isCodeInvalid(loginForm.getCode())) {
            return Result.fail("验证码无效");
        }
        //从redis中获取验证码
        String code = stringRedisTemplate.opsForValue().get(LOGIN_CODE_KEY + loginForm.getPhone());
        log.debug("code: " + code);
        if(!loginForm.getCode().equals(code)) {
            return Result.fail("请检查手机号或验证码");
        }
        //检查手机号是否注册
        User user = query().eq("phone", loginForm.getPhone()).one();
        //没有就注册
        if(user == null){
            log.debug("注册用户");
            user = createUser(loginForm);
        } else {
            log.debug("有用户，不用注册");
        }
        //将信息保存在redis中
        UserDTO userDTO = BeanUtil.copyProperties(user, UserDTO.class);
        Map<String, Object> map = new HashMap<>();
        map.put("id", String.valueOf(userDTO.getId()));
        map.put("nickName", userDTO.getNickName());
        String token = UUID.randomUUID().toString(true);
        String uuid = LOGIN_USER_KEY + token;
        stringRedisTemplate.opsForHash().putAll(uuid, map);
        stringRedisTemplate.expire(uuid, LOGIN_USER_TTL, TimeUnit.MINUTES);
        //返回token
        return Result.ok(token);
    }

    private User createUser(LoginFormDTO loginForm) {
        User user = new User();
        user.setNickName("user_" + RandomUtil.randomString(10));
        user.setPhone(loginForm.getPhone());
        boolean save = save(user);
        if(save){
            log.debug("保存成功");
        }
        return user;
    }

}
