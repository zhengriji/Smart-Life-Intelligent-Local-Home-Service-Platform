package com.jzo2o.market.controller.operation;


import com.jzo2o.common.model.PageResult;
import com.jzo2o.market.model.dto.request.CouponOperationPageQueryReqDTO;
import com.jzo2o.market.model.dto.response.CouponInfoResDTO;
import com.jzo2o.market.service.ICouponService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController("operationCouponController")
@RequestMapping("/operation/coupon")
@Api(tags = "运营端 - 优惠券相关接口")
public class CouponController {


    @Autowired
    private ICouponService couponService;


    @ApiOperation("根据Id查询优惠领取记录")
    @GetMapping("/pege")
    public PageResult<CouponInfoResDTO> findbyPage(CouponOperationPageQueryReqDTO reqDTO){
        return couponService.findByPage(reqDTO);
    }


}
