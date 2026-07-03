package com.jzo2o.market.service.impl;

import cn.hutool.core.util.NumberUtil;
import cn.hutool.db.DbRuntimeException;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.jzo2o.api.market.dto.request.CouponUseBackReqDTO;
import com.jzo2o.api.market.dto.request.CouponUseReqDTO;
import com.jzo2o.api.market.dto.response.AvailableCouponsResDTO;
import com.jzo2o.api.market.dto.response.CouponUseResDTO;
import com.jzo2o.common.expcetions.BadRequestException;
import com.jzo2o.common.expcetions.CommonException;
import com.jzo2o.common.expcetions.DBException;
import com.jzo2o.common.expcetions.ForbiddenOperationException;
import com.jzo2o.common.model.PageResult;
import com.jzo2o.common.utils.*;
import com.jzo2o.market.enums.ActivityStatusEnum;
import com.jzo2o.market.enums.CouponStatusEnum;
import com.jzo2o.market.mapper.CouponMapper;
import com.jzo2o.market.model.domain.Activity;
import com.jzo2o.market.model.domain.Coupon;
import com.jzo2o.market.model.domain.CouponUseBack;
import com.jzo2o.market.model.domain.CouponWriteOff;
import com.jzo2o.market.model.dto.request.CouponOperationPageQueryReqDTO;
import com.jzo2o.market.model.dto.request.SeizeCouponReqDTO;
import com.jzo2o.market.model.dto.response.ActivityInfoResDTO;
import com.jzo2o.market.model.dto.response.CouponInfoResDTO;
import com.jzo2o.market.service.IActivityService;
import com.jzo2o.market.service.ICouponService;
import com.jzo2o.market.service.ICouponUseBackService;
import com.jzo2o.market.service.ICouponWriteOffService;
import com.jzo2o.market.utils.CouponUtils;
import com.jzo2o.mvc.utils.UserContext;
import com.jzo2o.mysql.utils.PageUtils;
import com.jzo2o.redis.utils.RedisSyncQueueUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import static com.jzo2o.common.constants.ErrorInfo.Code.SEIZE_COUPON_FAILD;
import static com.jzo2o.market.constants.RedisConstants.RedisKey.*;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author itcast
 * @since 2023-09-16
 */
@Service
@Slf4j
public class CouponServiceImpl extends ServiceImpl<CouponMapper, Coupon> implements ICouponService {

    @Resource(name = "seizeCouponScript")
    private DefaultRedisScript<String> seizeCouponScript;

    @Resource
    private RedisTemplate redisTemplate;

    @Resource
    private IActivityService activityService;

    @Resource
    private ICouponUseBackService couponUseBackService;

    @Resource
    private ICouponWriteOffService couponWriteOffService;


    /**
     * 查询优惠券列表
     *
     * @param reqDTO 查询参数
     * @return 优惠券列表
     */
    @Override
    public PageResult<CouponInfoResDTO> findByPage(CouponOperationPageQueryReqDTO reqDTO) {
        if (reqDTO.getActivityId() == null){
            throw new ForbiddenOperationException("请选择活动");
        }

        Page<Coupon> page = PageUtils.parsePageQuery(reqDTO, Coupon.class);

        LambdaQueryWrapper<Coupon> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Coupon::getActivityId, reqDTO.getActivityId());

        page = this.page(page, wrapper);

        return PageUtils.toPage(page, CouponInfoResDTO.class);
    }

    /**
     * 已领取优惠卷过期
     */
    @Override
    public void processExpireCoupon() {
        this.lambdaUpdate()
                .eq(Coupon::getStatus, CouponStatusEnum.NO_USE.getStatus())
                .le(Coupon::getValidityTime, LocalDateTime.now())
                .set(Coupon::getStatus, CouponStatusEnum.INVALID.getStatus())
                .update();
    }

    /**
     * 领取优惠券
     *
     * @param reqDTO 领取参数
     */
    @Override
    public void seizeCoupon(SeizeCouponReqDTO reqDTO) {
        // 1.校验当前时间是否在活动期间
        ActivityInfoResDTO activityInfoByIdFromCache = activityService.getActivityInfoByIdFromCache(reqDTO.getId());
        if(activityInfoByIdFromCache == null || activityInfoByIdFromCache.getDistributeStartTime().isAfter(LocalDateTime.now())){
            throw new CommonException(SEIZE_COUPON_FAILD,"活动未开始");
        }
        if(activityInfoByIdFromCache.getDistributeEndTime().isBefore(LocalDateTime.now())){
            throw new CommonException(SEIZE_COUPON_FAILD,"活动已结束");
        }
        //2. 抢券
        //2-1 准备参数
        int  index = (int)(reqDTO.getId()% 10);
        String queueRedisKey = RedisSyncQueueUtils.getQueueRedisKey(COUPON_SEIZE_SYNC_QUEUE_NAME, index); // 队列名称
        String format = String.format(COUPON_RESOURCE_STOCK, index);// 库存redisKey
        String formatted = String.format(COUPON_SEIZE_LIST, activityInfoByIdFromCache.getId(), index);// 抢券redisKey
        log.debug("seize coupon keys -> couponSeizeListRedisKey->{},resourceStockRedisKey->{},couponSeizeListRedisKey->{},seizeCouponReqDTO.getId()->{},UserContext.currentUserId():{}",
                queueRedisKey, format,formatted , reqDTO.getId(), UserContext.currentUserId());
        //2-2 执行抢券脚本
        Object executed = redisTemplate.execute(
                seizeCouponScript,
                Arrays.asList(queueRedisKey, format, formatted),
                reqDTO.getId(), UserContext.currentUserId()// 参数
        );
        //3. 返回结果
        if(executed == null){
            throw new CommonException(SEIZE_COUPON_FAILD,"抢券失败");
        }
        long parseLong = NumberUtil.parseLong(executed.toString());
        if(parseLong > 0){
            return;
        } else if (parseLong == -1) {
            throw new CommonException(SEIZE_COUPON_FAILD,"限领一张");
        } else if (parseLong == -2 || parseLong == -4) {
            throw new CommonException(SEIZE_COUPON_FAILD,"已抢完");
        } else if (parseLong == -3) {
            throw new CommonException(SEIZE_COUPON_FAILD,"抢券失败");
        }
    }

    /**
     * 查询用户优惠券
     *
     * @param lastId
     * @param userId
     * @param status
     * @return
     */
    @Override
    public List<CouponInfoResDTO> findMyCoupon(Long lastId, Long userId, Integer status) {
        List<Coupon> list = this.lambdaQuery()
                .eq(Coupon::getUserId, userId)
                .eq(Coupon::getStatus, status)
                .gt(Coupon::getId, lastId)
                .orderByDesc(Coupon::getCreateTime)
                .last("limit 10")
                .list();
        return BeanUtils.copyToList(list, CouponInfoResDTO.class);
    }

    /**
     * 查询用户可用优惠券
     *
     * @param totalAmount
     * @return
     */
    @Override
    public List<AvailableCouponsResDTO> getAvailable(BigDecimal totalAmount) {
        //优惠金额：小于订单金额
        //1. 查询用户优惠券
        List<Coupon> list = this.lambdaQuery()
                .eq(Coupon::getUserId, UserContext.currentUserId())// 用户id
                .eq(Coupon::getStatus, CouponStatusEnum.NO_USE.getStatus()) // 未使用
                .ge(Coupon::getValidityTime, LocalDateTime.now())// 有效期
                .le(Coupon::getAmountCondition, totalAmount)// 订单金额
                .list();

        //优惠金额：大于订单金额
        List<Coupon> collect = list.stream()
                .map(e -> e.setAmountCondition(CouponUtils.calDiscountAmount(e, totalAmount))) //获取每个优惠券对应当前订单的优惠金额
                .filter(e ->
                        e.getDiscountAmount().compareTo(new BigDecimal(0)) > 0
                                && e.getDiscountAmount().compareTo(totalAmount) < 0
                )
                .sorted(Comparator.comparing(Coupon::getDiscountAmount).reversed())// 按优惠金额排序
                .collect(Collectors.toList());


        return BeanUtils.copyToList(collect, AvailableCouponsResDTO.class);
    }

    /**
     * 优惠券使用
     *
     * @param reqDTO
     * @return
     */
    @Transactional(rollbackFor = Exception.class)
    @Override
    public CouponUseResDTO use(CouponUseReqDTO reqDTO) {
        //1. 校验优惠券信息: 只有订单金额大于等于满减金额，并且优惠券在有效状态方可使用
        Coupon coupon = this.lambdaQuery()
                .eq(Coupon::getUserId, UserContext.currentUserId())// 用户id
                .eq(Coupon::getStatus, CouponStatusEnum.NO_USE.getStatus())// 未使用
                .eq(Coupon::getValidityTime, LocalDateTime.now()) // 有效期
                .le(Coupon::getAmountCondition, reqDTO.getTotalAmount())
                .eq(Coupon::getId, reqDTO.getId())
                .one();
        if(coupon == null){
            throw new ForbiddenOperationException("优惠券核销失败");
        }
        //2. 修改优惠券表中该优惠券的使用状态（已使用）、使用时间（当前时间）、订单id（订单微服务传入）
        coupon.setStatus(CouponStatusEnum.USED.getStatus()); // 已使用
        coupon.setUseTime(LocalDateTime.now()); // 使用时间
        coupon.setOrdersId(reqDTO.getOrdersId().toString());// 订单id
        this.updateById(coupon);
        //3. 向优惠券核销表添加一条记录
        CouponWriteOff couponWriteOff = new CouponWriteOff();
        couponWriteOff.setCouponId(reqDTO.getId());
        couponWriteOff.setUserId(UserContext.currentUserId());
        couponWriteOff.setOrdersId(reqDTO.getOrdersId());
        couponWriteOff.setActivityId(coupon.getActivityId());
        couponWriteOff.setWriteOffTime(LocalDateTime.now());
        couponWriteOff.setWriteOffManPhone(coupon.getUserPhone());
        couponWriteOff.setWriteOffManName(coupon.getUserName());
        couponWriteOffService.save(couponWriteOff);
        //4. 核销成功返回最终优惠的金额
        BigDecimal discountAmount = CouponUtils.calDiscountAmount(coupon, reqDTO.getTotalAmount());
        CouponUseResDTO couponUseResDTO = new CouponUseResDTO();
        couponUseResDTO.setDiscountAmount(discountAmount);
        return couponUseResDTO;
    }

    /**
     * 优惠券使用退回
     *
     * @param reqDTO
     */
    @Override
    public void useBack(CouponUseBackReqDTO reqDTO) {
//        1. 检查优惠券是否有核销记录，没有则不需要退回
        CouponWriteOff couponWriteOff = couponWriteOffService.lambdaQuery()
                .eq(CouponWriteOff::getUserId, reqDTO.getUserId())
                .eq(CouponWriteOff::getOrdersId, reqDTO.getOrdersId())
                .one();
        if(couponWriteOff == null){
            throw new ForbiddenOperationException("优惠券使用退回失败,没有对应的核销记录");
        }
//        2. 在优惠券退回表中添加记录
        CouponUseBack couponUseBack = new CouponUseBack();
        couponUseBack.setCouponId(couponWriteOff.getCouponId());//优惠券id 千万不要从couponUseBackReqDTO对象中获取
        couponUseBack.setUserId(reqDTO.getUserId());
        couponUseBack.setUseBackTime(LocalDateTime.now());
        couponUseBack.setWriteOffTime(couponWriteOff.getWriteOffTime());
        couponUseBackService.save(couponUseBack);
//        3. 更新优惠券表中的状态字段，并清空订单id及使用时间字段
        Coupon coupon = this.getById(couponWriteOff.getCouponId());
        if(coupon == null){
            throw new ForbiddenOperationException("优惠券使用退回失败,没有对应的优惠券");
        }

        Activity activity = activityService.getById(coupon.getActivityId());
        if(activity == null){
            throw new ForbiddenOperationException("优惠券使用退回失败,没有对应的活动");
        }
//        如果优惠券已过期则标记为已失效，如果未过期，则标记为未使用
        CouponStatusEnum  couponStatusEnum = coupon.getValidityTime().isAfter(LocalDateTime.now())
                ? CouponStatusEnum.NO_USE : CouponStatusEnum.INVALID;
//                如果优惠券对应的活动已作废则标记为已作废
        if(activity.getStatus() == ActivityStatusEnum.VOIDED.getStatus()){
            couponStatusEnum = CouponStatusEnum.VOIDED;
        }
//       更新优惠券表
        boolean b = this.lambdaUpdate()
                .set(Coupon::getStatus, couponStatusEnum.getStatus())
                .set(Coupon::getUseTime, null)
                .set(Coupon::getOrdersId, null)
                .eq(Coupon::getId, coupon.getId())
                .update();

        if(!b){
            throw new ForbiddenOperationException("优惠券使用退回失败,更新优惠券失败");
        }

        //        4. 删除优惠券核销表中的相关记录
        boolean b1 = couponWriteOffService.removeById(couponWriteOff.getId());
        if(!b1){
            throw new ForbiddenOperationException("优惠券使用退回失败,删除优惠券核销记录失败");
        }
    }
}
