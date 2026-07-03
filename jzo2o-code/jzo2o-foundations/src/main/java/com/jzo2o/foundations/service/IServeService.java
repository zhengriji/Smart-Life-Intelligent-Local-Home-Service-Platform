package com.jzo2o.foundations.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.jzo2o.api.foundations.dto.response.RegionSimpleResDTO;
import com.jzo2o.api.foundations.dto.response.ServeAggregationResDTO;
import com.jzo2o.common.model.PageResult;
import com.jzo2o.foundations.model.domain.Region;
import com.jzo2o.foundations.model.domain.Serve;
import com.jzo2o.foundations.model.dto.request.RegionPageQueryReqDTO;
import com.jzo2o.foundations.model.dto.request.RegionUpsertReqDTO;
import com.jzo2o.foundations.model.dto.request.ServePageQueryReqDTO;
import com.jzo2o.foundations.model.dto.request.ServeUpsertReqDTO;
import com.jzo2o.foundations.model.dto.response.*;

import java.util.List;

/**
 * 区域服务管理
 *
 * @author itcast
 * @create 2023/7/17 16:49
 **/
public interface IServeService extends IService<Serve> {

    /**
     * 分页查询
     *
     * @param reqDTO 查询参数
     * @return 服务信息分页结果
     */
    PageResult<ServeResDTO> findPage(ServePageQueryReqDTO reqDTO);

    /**
     * 新增服务信息
     *
     * @param dtolist 服务信息
     */
    void add(List<ServeUpsertReqDTO> dtolist);

    /**
     * 删除服务信息
     *
     * @param id 服务信息id
     */
    void deleteById(Long id);

    /**
     * 上架服务信息
     *
     * @param id 服务信息id
     */
    void onSale(Long id);

    /**
     * 下架服务信息
     *
     * @param id 服务信息id
     */
    void offSale(Long id);

    /**
     * 置顶服务信息
     *
     * @param id 服务信息id
     */
    void onHotbyID(Long id);

    /**
     * 取消置顶服务信息
     *
     * @param id 服务信息id
     */
    void offHotbyID(Long id);

    /**
     * 一级服务列表
     *
     * @param regionId 区域id
     * @return 服务列表
     */
    List<ServeCategoryResDTO> firstPageServeList(Long regionId);

    /**
     * 热门服务列表
     *
     * @param regionId 区域id
     * @return 服务列表
     */
    List<ServeAggregationSimpleResDTO> hotServeList(Long regionId);

    /**
     * 服务详情
     *
     * @param id 服务id
     * @return 服务详情
     */
    ServeAggregationSimpleResDTO serveDetail(Long id);

    /**
     * 服务分类列表
     *
     * @param regionId 区域id
     * @return 服务分类列表
     */
    List<ServeAggregationTypeSimpleResDTO> serveTypeList(Long regionId);

    /**
     * 服务搜索
     *
     * @param cityCode 城市编码
     * @param keyword  关键词
     * @param serveTypeId 服务类型id
     * @return 服务列表
     */
    List<ServeSimpleResDTO> search(String cityCode, String keyword, Long serveTypeId);

    /**
     * 服务详情
     *
     * @param id 服务id
     * @return 服务详情
     */
    ServeAggregationResDTO findServeDetailById(Long id);
}