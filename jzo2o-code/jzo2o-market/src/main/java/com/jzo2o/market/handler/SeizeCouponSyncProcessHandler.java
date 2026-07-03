package com.jzo2o.market.handler;

import com.jzo2o.api.customer.CommonUserApi;
import com.jzo2o.api.customer.dto.response.CommonUserResDTO;
import com.jzo2o.common.expcetions.CommonException;
import com.jzo2o.common.utils.NumberUtils;
import com.jzo2o.market.enums.ActivityStatusEnum;
import com.jzo2o.market.mapper.ActivityMapper;
import com.jzo2o.market.mapper.CouponMapper;
import com.jzo2o.market.model.domain.Activity;
import com.jzo2o.market.model.domain.Coupon;
import com.jzo2o.redis.handler.SyncProcessHandler;
import com.jzo2o.redis.model.SyncMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

import static com.jzo2o.market.constants.RedisConstants.RedisKey.COUPON_SEIZE_SYNC_QUEUE_NAME;

//Bean的名字编写规则
// 队列名称：QUEUE:COUPON:SEIZE:SYNC:{8},把开头部分（QUEUE:）和序号部分（:{8}）去掉。
// 截取后为：COUPON:SEIZE:SYNC
@Component(COUPON_SEIZE_SYNC_QUEUE_NAME)
@Slf4j
public class SeizeCouponSyncProcessHandler implements SyncProcessHandler<Object> {

    @Autowired
    private CouponMapper couponMapper;

    @Autowired
    private ActivityMapper activityMapper;

    @Autowired
    private CommonUserApi commonUserApi;
    /**
     * 批量处理同步队列中的数据
     *
     * @param multiData
     */
    @Override
    public void batchProcess(List<SyncMessage<Object>> multiData) {
            throw new UnsupportedOperationException("暂不支持批量处理");
    }

    /**
     * 单一处理数据
     *
     * @param singleData
     */
    @Override
    public void singleProcess(SyncMessage<Object> singleData) {
        log.info("获取要同步抢券结果数据： {}", singleData);
        long userId = NumberUtils.parseLong(singleData.getKey());// 用户ID
        long activityId = NumberUtils.parseLong(singleData.getValue().toString());// 活动ID

        log.info("用户ID：{}，活动ID：{}", userId, activityId);

        //1. 根据优惠券id查询对象
        Activity activity = activityMapper.selectById(activityId);
        if (activity == null){
            return;
        }
        //2. 根据userId查询信息
        CommonUserResDTO userResDTO = commonUserApi.findById(userId);
        if (userResDTO == null){
            return;
        }
        //3. 向优惠券表插入数据
        Coupon coupon = new Coupon();
        coupon.setName(activity.getName());//优惠券名称, 使用活动名称
        coupon.setUserId(userId);
        coupon.setUserName(userResDTO.getNickname());
        coupon.setUserPhone(userResDTO.getPhone());
        coupon.setActivityId(activityId);
        coupon.setType(activity.getType());
        coupon.setDiscountRate(activity.getDiscountRate());
        coupon.setDiscountAmount(activity.getDiscountAmount());
        coupon.setAmountCondition(activity.getAmountCondition());
        coupon.setValidityTime(LocalDateTime.now().plusDays(activity.getValidityDays()));//有效期
        coupon.setStatus(ActivityStatusEnum.NO_DISTRIBUTE.getStatus());
        couponMapper.insert(coupon);
        //4. 扣减数据库表中的库存
        //update activity set stock_num = stock_num - 1 where id = 活动id and stock_num > 0
        int i = activityMapper.deductStock(activityId);
        if (i <= 0){
            throw new CommonException("同步失败");
        }
    }
}
