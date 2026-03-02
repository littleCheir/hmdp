package com.hmdp.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.hmdp.entity.User;
import com.hmdp.service.IUserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.repository.query.QueryMethod;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class UserServiceImplTest {

    @Autowired
    private IUserService userService;

    @Test
    void testRemove() {
        QueryWrapper<User> wrapper = new QueryWrapper<User>().eq("phone", "13456789001");
        userService.remove(wrapper);
    }

    @Test
    void testGet() {
        QueryWrapper<User> wrapper = new QueryWrapper<User>().eq("phone", "13456789001");
        User one = userService.getOne(wrapper);
        System.out.println(one);
    }

}