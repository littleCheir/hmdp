package com.hmdp.service.impl;

import cn.hutool.core.bean.BeanUtil;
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
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpSession;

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

    @Override
    public Result sendCode(String phone, HttpSession session) {
        if (RegexUtils.isPhoneInvalid(phone)) {
            return Result.fail("手机号无效");
        }
        String code = RandomUtil.randomNumbers(6);
        session.setAttribute("code_" + phone, code);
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
        String code = String.valueOf(session.getAttribute("code_" + loginForm.getPhone()));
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
        //将信息保存再session中
        session.setAttribute("user", BeanUtil.copyProperties(user, UserDTO.class));
        return Result.ok();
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
