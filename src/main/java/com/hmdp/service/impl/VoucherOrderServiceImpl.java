package com.hmdp.service.impl;

import com.hmdp.dto.Result;
import com.hmdp.entity.SeckillVoucher;
import com.hmdp.entity.Voucher;
import com.hmdp.entity.VoucherOrder;
import com.hmdp.mapper.VoucherOrderMapper;
import com.hmdp.service.ISeckillVoucherService;
import com.hmdp.service.IVoucherOrderService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hmdp.service.IVoucherService;
import com.hmdp.utils.RedisWorker;
import com.hmdp.utils.SimpleRedisLock;
import com.hmdp.utils.UserHolder;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Collections;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@Service
public class VoucherOrderServiceImpl extends ServiceImpl<VoucherOrderMapper, VoucherOrder> implements IVoucherOrderService {

    private final StringRedisTemplate stringRedisTemplate;
    private final ISeckillVoucherService seckillVoucherService;
    private final RedisWorker redisWorker;
    private final VoucherOrderServiceImpl voucherOrderService;

    public VoucherOrderServiceImpl(ISeckillVoucherService seckillVoucherService, StringRedisTemplate stringRedisTemplate, RedisWorker redisWorker, @Lazy VoucherOrderServiceImpl voucherOrderService) {
        this.seckillVoucherService = seckillVoucherService;
        this.stringRedisTemplate = stringRedisTemplate;
        this.redisWorker = redisWorker;
        this.voucherOrderService = voucherOrderService;
    }

    //Lua脚本
    private static final DefaultRedisScript<Long> SECKILL_SCRIPT;
    static  {
        SECKILL_SCRIPT = new DefaultRedisScript<>();
        SECKILL_SCRIPT.setLocation(new ClassPathResource("seckill.lua"));
        SECKILL_SCRIPT.setResultType(Long.class);
    }

    @Override
    public Result seckillVoucher(Long voucherId) {
        //调用Lua脚本
        Long result = stringRedisTemplate.execute(
                SECKILL_SCRIPT,
                Collections.emptyList(),
                voucherId.toString(),
                UserHolder.getUser().getId().toString()
        );
        //错误信息
        long r = result.longValue();
        if(r != 0) {
            return Result.fail(r == 1 ? "库存不足" : "不能重复下单");
        }
        //生成订单id
        long orderId = redisWorker.nextId("order");
        // TODO 将信息保存到阻塞队列中

        return Result.ok(orderId);
    }


    /**
     * 以下是使用分布式锁解决超卖问题与完成一人一单功能
     */
/*    @Override
    public Result seckillVoucher(Long voucherId) {
        //1.查询优惠券
        SeckillVoucher voucher = seckillVoucherService.getById(voucherId);
        //2.判断秒杀是否在允许时间范围内
        if(voucher.getBeginTime().isAfter(LocalDateTime.now()) ||
        voucher.getEndTime().isBefore(LocalDateTime.now())) {
            return Result.fail("不在秒杀时间范围内");
        }
        //3.判断库存是否充足
        if(voucher.getStock() <= 0) {
            return Result.fail("库存不足");
        }

        //分布式锁解决集群模式下的线程安全问题
        //创建锁对象
        SimpleRedisLock simpleRedisLock = new SimpleRedisLock("order:", stringRedisTemplate);
        //获取锁
        boolean success = simpleRedisLock.tryLock(1200L);
        if(!success) {
            return Result.fail("不能重复下单");
        }
        try {
            return voucherOrderService.createOrder(voucher);
        } finally {
            simpleRedisLock.unLock();
        }
    }

    @Transactional
    public Result createOrder(SeckillVoucher voucher) {
        //一人一单功能
        Integer count = voucherOrderService.query()
                .eq("voucher_id", voucher.getVoucherId())
                .eq("user_id", UserHolder.getUser().getId())
                .count();
        if(count != 0) {
            return Result.fail("不能重复下单");
        }

        //4.扣减库存
        boolean success = seckillVoucherService.update()
                .setSql("stock = stock - 1")
                .eq("voucher_id", voucher.getVoucherId())
                .gt("stock", 0)
                .update();
        if(!success) {
            return Result.fail("扣减失败");
        }
        //5.创建订单
        VoucherOrder voucherOrder = new VoucherOrder();
        long orderId = redisWorker.nextId("order");
        voucherOrder.setId(orderId);
        voucherOrder.setVoucherId(voucher.getVoucherId());
        voucherOrder.setUserId(UserHolder.getUser().getId());
        save(voucherOrder);
        //返回订单id
        return Result.ok(orderId);
    }*/

}
