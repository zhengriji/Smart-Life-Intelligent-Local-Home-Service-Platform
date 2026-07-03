package com.jzo2o.market.service;

import com.jzo2o.api.market.dto.request.CouponUseBackReqDTO;
import com.jzo2o.api.market.dto.request.CouponUseReqDTO;
import com.jzo2o.api.market.dto.response.AvailableCouponsResDTO;
import com.jzo2o.api.market.dto.response.CouponUseResDTO;
import com.jzo2o.common.model.PageResult;
import com.jzo2o.market.model.domain.Coupon;
import com.baomidou.mybatisplus.extension.service.IService;
import com.jzo2o.market.model.dto.request.CouponOperationPageQueryReqDTO;
import com.jzo2o.market.model.dto.request.SeizeCouponReqDTO;
import com.jzo2o.market.model.dto.response.CouponInfoResDTO;

import java.math.BigDecimal;
import java.util.List;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author itcast
 * @since 2023-09-16
 */
public interface ICouponService extends IService<Coupon> {


    /**
     * 查询优惠券列表
     *
     * @param reqDTO 查询参数
     * @return 优惠券列表
     */
    PageResult<CouponInfoResDTO> findByPage(CouponOperationPageQueryReqDTO reqDTO);


    /**
     * 已领取优惠卷过期
     *
     */
    void processExpireCoupon();

    /**
     * 领取优惠券
     *
     * @param reqDTO 领取参数
     */
    void seizeCoupon(SeizeCouponReqDTO reqDTO);

    /**
     * 查询用户优惠券
     *
     * @param lastId
     * @param userId
     * @param status
     * @return
     */
    List<CouponInfoResDTO> findMyCoupon(Long lastId, Long userId, Integer status);

    /**
     * 查询用户可用优惠券
     *
     * @param totalAmount
     * @return
     */
    List<AvailableCouponsResDTO> getAvailable(BigDecimal totalAmount);

    /**
     * 优惠券使用
     *
     * @param reqDTO
     * @return
     */
    CouponUseResDTO use(CouponUseReqDTO reqDTO);

    /**
     * 优惠券使用退回
     *
     * @param reqDTO
     */
    void useBack(CouponUseBackReqDTO reqDTO);
}
