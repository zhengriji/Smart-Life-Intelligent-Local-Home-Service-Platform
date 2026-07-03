package com.jzo2o.market.service;

import com.jzo2o.common.model.PageResult;
import com.jzo2o.market.model.domain.Activity;
import com.baomidou.mybatisplus.extension.service.IService;
import com.jzo2o.market.model.dto.request.ActivityQueryForPageReqDTO;
import com.jzo2o.market.model.dto.request.ActivitySaveReqDTO;
import com.jzo2o.market.model.dto.response.ActivityInfoResDTO;
import com.jzo2o.market.model.dto.response.SeizeCouponInfoResDTO;

import java.util.List;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author itcast
 * @since 2023-09-16
 */
public interface IActivityService extends IService<Activity> {

    /**
     * 新增或修改一个优惠券活动
     *
     * @param reqDTO 优惠券活动
     */
    void saveOrUpdateActivity(ActivitySaveReqDTO reqDTO);

    /**
     * 查询优惠券活动列表
     *
     * @param reqDTO 查询参数
     * @return 优惠券活动列表
     */
    PageResult<ActivityInfoResDTO> findByPage(ActivityQueryForPageReqDTO reqDTO);

    /**
     * 根据id查询优惠券活动
     *
     * @param id 优惠券活动id
     * @return 优惠券活动
     */
    ActivityInfoResDTO findById(Long id);

    /**
     * 撤销优惠券活动
     *
     * @param id 优惠券活动id
     */
    void revoke(Long id);

    /**
     * 活动状态到期变更任务
     */
    void updateStatus();

    /**
     * 预热活动缓存
     */
    void preHeat();

    /**
     * 查询抢购列表
     *
     * @param tabType 1:进行中 2:已结束
     * @return 抢购列表
     */
    List<SeizeCouponInfoResDTO> queryForListPage(Integer tabType);

    /**
     * 根据id查询活动信息
     *
     * @param id 活动id
     */
    ActivityInfoResDTO getActivityInfoByIdFromCache(Long id);
}
