package com.jzo2o.market.controller.consumer;


import com.jzo2o.market.model.dto.request.SeizeCouponReqDTO;
import com.jzo2o.market.model.dto.response.CouponInfoResDTO;
import com.jzo2o.market.service.ICouponService;
import com.jzo2o.mvc.utils.UserContext;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController("consumerCouponController")
@RequestMapping("/consumer/coupon")
@Api(tags = "用户端-优惠券相关接口")
public class CouponController {
    @Autowired
    private ICouponService couponService;

    @ApiOperation("抢券")
    @PostMapping("/seize")
    public void seizeCoupon(@RequestBody SeizeCouponReqDTO reqDTO) {
        couponService.seizeCoupon(reqDTO);
    }

    @GetMapping("/my")
    @ApiOperation("查询我的优惠券")
    public List<CouponInfoResDTO> findMyCoupon(Long lastId, Integer status ) {
        return couponService.findMyCoupon(lastId, UserContext.currentUserId(), status);
    }


}
