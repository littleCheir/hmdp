package com.hmdp.interceptor;

import com.hmdp.dto.UserDTO;
import com.hmdp.entity.User;
import com.hmdp.utils.RedisConstants;
import com.hmdp.utils.UserHolder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class LoginInterceptor implements HandlerInterceptor {

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        //根据传入的token取出user对象
        String uuid = request.getHeader("authorization");
        String token = RedisConstants.LOGIN_USER_KEY + uuid;
        Map<Object, Object> map = stringRedisTemplate.opsForHash().entries(token);
        //校验是否存在对象
        if(map.isEmpty()) {
            response.setStatus(401);
            return false;
        }
        log.debug("已登录");
        //根据map构建出userDTO
        UserDTO userDTO = new UserDTO();
        userDTO.setId(Long.parseLong((String) map.get("id")));
        userDTO.setNickName((String) map.get("nickName"));
        //将dto保存到线程中
        UserHolder.saveUser(userDTO);
        //刷新token有效期
        stringRedisTemplate.expire("token", RedisConstants.LOGIN_USER_TTL, TimeUnit.MINUTES);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        UserHolder.removeUser();
    }
}
