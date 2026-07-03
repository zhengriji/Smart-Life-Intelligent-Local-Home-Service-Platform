package com.jzo2o.foundations.controller.operation;


import com.jzo2o.common.model.PageResult;
import com.jzo2o.common.model.Result;
import com.jzo2o.foundations.model.domain.Serve;
import com.jzo2o.foundations.model.dto.request.ServePageQueryReqDTO;
import com.jzo2o.foundations.model.dto.request.ServeUpsertReqDTO;
import com.jzo2o.foundations.model.dto.response.ServeResDTO;
import com.jzo2o.foundations.service.IServeService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

/**
 * 运营端 - 区域服务相关接口
 */
@RestController("operationServeController")
@RequestMapping("/operation/serve")
@Api(tags = "运营端 - 区域服务相关接口")
public class ServeController {

    @Autowired
    private IServeService serveService;
    /**
     * 查询区域分页查询
     * @param reqDTO
     * @return
     */
    @GetMapping("/page")
    @ApiOperation("查询区域分页查询")
    public PageResult<ServeResDTO> page(ServePageQueryReqDTO reqDTO ){
        return serveService.findPage(reqDTO);
    }

    /**
     * 新增服务信息
     * @param dtolist
     * @return
     */
    @PostMapping("/batch")
    @ApiOperation("新增服务信息")
    public Result add(@RequestBody List<ServeUpsertReqDTO> dtolist){
        serveService.add(dtolist);
        return Result.ok();
    }

    /**
     * 修改服务价格
     * @param id
     * @param price
     */
    @PutMapping("/{id}")
    @ApiOperation("修改服务价格")
    @ApiImplicitParams({
            @ApiImplicitParam(name = "id", value = "服务id", required = true, dataTypeClass = Long.class),
            @ApiImplicitParam(name = "price", value = "服务修改后的价格", required = true, dataTypeClass = BigDecimal.class)
    })
    public void update(@PathVariable("id") Long id, BigDecimal price){
        Serve serve = new Serve();
        serve.setId(id);
        serve.setPrice(price);
        serveService.updateById(serve);//更新
    }
    /**
     * 删除服务信息
     * @param id
     */
    @DeleteMapping("/{id}")
    @ApiOperation("删除服务信息")
    @ApiImplicitParam(name = "id", value = "服务id", required = true, dataTypeClass = Long.class)
    public void delete(@PathVariable("id") Long id){
        serveService.deleteById(id);
    }
    /**
     * 上架服务
     * @param id
     */
    @PutMapping("/onSale/{id}")
    @ApiOperation("上架服务")
    @ApiImplicitParam(name = "id", value = "服务id", required = true, dataTypeClass = Long.class)
    public void onSale(@PathVariable("id") Long id){
        serveService.onSale(id);
    }
    /**
     * 下架服务
     * @param id
     */
    @PutMapping("/offSale/{id}")
    @ApiOperation("下架服务")
    @ApiImplicitParam(name = "id", value = "服务id", required = true, dataTypeClass = Long.class)
    public void offSale(@PathVariable("id") Long id){
        serveService.offSale(id);
    }
    /**
     * 设置热门状态
     * @param id
     * @return
     */
    @PutMapping("/onHot/{id}")
    @ApiOperation("设置热门状态")
    @ApiImplicitParam(name = "id", value = "服务id", required = true, dataTypeClass = Long.class)
    public void onHot(@PathVariable("id") Long id){
        serveService.onHotbyID(id);
    }

    /**
     * 取消热门状态
     * @param id
     * @return
     */
    @PutMapping("/offHot/{id}")
    @ApiOperation("取消热门状态")
    @ApiImplicitParam(name = "id", value = "服务id", required = true, dataTypeClass = Long.class)
    public void offHot(@PathVariable("id") Long id){
        serveService.offHotbyID(id);
    }
}
