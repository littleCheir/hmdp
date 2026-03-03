package com.hmdp.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.hmdp.dto.Result;
import com.hmdp.entity.Shop;
import com.hmdp.mapper.ShopMapper;
import com.hmdp.service.IShopService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hmdp.utils.RedisConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.TimeUnit;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@Slf4j
@Service
public class ShopServiceImpl extends ServiceImpl<ShopMapper, Shop> implements IShopService {

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Override
    public Result queryById(Long id) {
        //从redis中查询商铺信息
        String key = RedisConstants.CACHE_SHOP_KEY + id;
        String shop = stringRedisTemplate.opsForValue().get(key);
        //判断是否存在与返回
        if(!StrUtil.isBlank(shop)) {
            Shop shop1 = JSONUtil.toBean(shop, Shop.class);
            return Result.ok(shop1);
        }
        //如果是""时，表示无数据且之前被访问过，直接返回
        if (shop != null) {
            return Result.fail("商铺不存在!!!");
        }
        //不存在，根据id查询数据库
        Shop shop1 = getById(id);
        //判断是否存在，不存在时返回错误，并将""缓存入redis中，解决缓存穿透问题
        if(shop1 == null) {
            stringRedisTemplate.opsForValue().set(key, "", RedisConstants.CACHE_NULL_TTL, TimeUnit.MINUTES);
            return Result.fail("商铺不存在!!!");
        }
        //存在时缓存redis中，本方法采用value为String的方式缓存
        stringRedisTemplate.opsForValue().set(key, JSONUtil.toJsonStr(shop1), RedisConstants.CACHE_TTL, TimeUnit.MINUTES);
        return Result.ok(shop1);
    }

    @Override
    @Transactional
    public Result update(Shop shop) {
        Long id = shop.getId();
        if(id == null) {
            return Result.fail("商铺id不能为空");
        }
        //更新数据库
        updateById(shop);
        //删除缓存
        stringRedisTemplate.delete(RedisConstants.CACHE_SHOP_KEY + id);
        return Result.ok();
    }

}
