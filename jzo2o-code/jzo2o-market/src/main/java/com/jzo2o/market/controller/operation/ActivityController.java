package com.jzo2o.market.controller.operation;


import com.jzo2o.common.model.PageResult;
import com.jzo2o.market.model.dto.request.ActivityQueryForPageReqDTO;
import com.jzo2o.market.model.dto.request.ActivitySaveReqDTO;
import com.jzo2o.market.model.dto.response.ActivityInfoResDTO;
import com.jzo2o.market.service.IActivityService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController("operationActivityControlle")
@RequestMapping("/operation/activity")
@Api(tags = "运营端 - 优惠卷活动相关接口")
public class ActivityController {

    @Autowired
    private IActivityService activityService;

    @ApiOperation("新增或修改一个优惠卷接口")
    @PostMapping("/save")
    public void saveOrUpdate(@RequestBody ActivitySaveReqDTO reqDTO){
         activityService.saveOrUpdateActivity(reqDTO);
    }

    @ApiOperation("查询优惠卷活动列表")
    @GetMapping("/page")
    public PageResult<ActivityInfoResDTO> findByPage(ActivityQueryForPageReqDTO reqDTO){
        return activityService.findByPage(reqDTO);
    }

    @GetMapping("/{id}")
    @ApiOperation("查询优惠卷活动详情")
    public ActivityInfoResDTO getById(@PathVariable Long id){
        return activityService.findById(id);
    }

    @PostMapping("/revoke/{id}")
    @ApiOperation("撤销优惠券")
    public  void revoke(@PathVariable Long id){
        activityService.revoke(id);
    }

}
