package com.jzo2o.market.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.jzo2o.common.expcetions.BadRequestException;
import com.jzo2o.common.expcetions.ForbiddenOperationException;
import com.jzo2o.common.model.PageResult;
import com.jzo2o.common.utils.*;
import com.jzo2o.market.constants.TabTypeConstants;
import com.jzo2o.market.enums.ActivityStatusEnum;
import com.jzo2o.market.enums.CouponStatusEnum;
import com.jzo2o.market.mapper.ActivityMapper;
import com.jzo2o.market.mapper.CouponMapper;
import com.jzo2o.market.model.domain.Activity;
import com.jzo2o.market.model.domain.Coupon;
import com.jzo2o.market.model.domain.CouponWriteOff;
import com.jzo2o.market.model.dto.request.ActivityQueryForPageReqDTO;
import com.jzo2o.market.model.dto.request.ActivitySaveReqDTO;
import com.jzo2o.market.model.dto.response.ActivityInfoResDTO;
import com.jzo2o.market.model.dto.response.CountResDTO;
import com.jzo2o.market.model.dto.response.SeizeCouponInfoResDTO;
import com.jzo2o.market.service.IActivityService;
import com.jzo2o.market.service.ICouponService;
import com.jzo2o.market.service.ICouponWriteOffService;
import com.jzo2o.mysql.utils.PageUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import static com.jzo2o.market.constants.RedisConstants.RedisKey.*;
import static com.jzo2o.market.enums.ActivityStatusEnum.*;



/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author itcast
 * @since 2023-09-16
 */
@Service
public class ActivityServiceImpl extends ServiceImpl<ActivityMapper, Activity> implements IActivityService {
    private static final int MILLION = 1000000;

    @Resource
    private RedisTemplate redisTemplate;

    @Resource
    private ICouponService couponService;

    @Resource
    private ICouponWriteOffService couponWriteOffService;
    @Autowired
    private CouponMapper couponMapper;


    /**
     * 新增或修改一个优惠券活动
     *
     * @param reqDTO 优惠券活动
     */
    @Override
    public void saveOrUpdateActivity(ActivitySaveReqDTO reqDTO) {
        //1. 参数校验
        reqDTO.check();
        //2. 封装数据
        Activity activity = BeanUtil.copyProperties(reqDTO, Activity.class);
        activity.setStatus(NO_DISTRIBUTE.getStatus());//默认未发放
        activity.setStockNum(reqDTO.getTotalNum());//库存数量

        //3. 保存或修改
        this.saveOrUpdate( activity);
    }

    /**
     * 查询优惠券活动列表
     *
     * @param reqDTO 查询参数
     * @return 优惠券活动列表
     */
    @Override
    public PageResult<ActivityInfoResDTO> findByPage(ActivityQueryForPageReqDTO reqDTO) {
        //1. 设置分页条件
        Page<Activity> page = PageUtils.parsePageQuery(reqDTO, Activity.class);
        //2. 设置业务条件
        LambdaQueryWrapper<Activity> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(reqDTO.getId() != null, Activity::getId, reqDTO.getId())
                .like(StringUtils.isNotEmpty(reqDTO.getName()),Activity::getName, reqDTO.getName())
                .eq(reqDTO.getType() != null, Activity::getType, reqDTO.getType())
                .eq(reqDTO.getStatus() != null, Activity::getStatus, reqDTO.getStatus());

        //3. 执行分页查询
        page = this.page(page, queryWrapper);
        if (CollUtil.isEmpty(page.getRecords())){
            return new PageResult<ActivityInfoResDTO>(page.getPages(),page.getTotal(),List.of());
        }

        List<Long> activityIdList
                = page.getRecords().stream().map(Activity::getId).collect(Collectors.toList());

        List<CountResDTO>  countResDTOList =  couponMapper.countByActivityIdList(activityIdList);

        Map<Long, Integer> receiveNumMap = countResDTOList.stream().collect(Collectors.toMap(CountResDTO::getActivityId, CountResDTO::getNum));

        List<ActivityInfoResDTO> list = page.getRecords().stream().map(e -> {
            ActivityInfoResDTO dto = BeanUtil.copyProperties(e, ActivityInfoResDTO.class);
            
            dto.setReceiveNum(receiveNumMap.getOrDefault(e.getId(), 0));

            Integer count = couponWriteOffService.lambdaQuery().eq(CouponWriteOff::getActivityId, e.getId()).count();
            dto.setWriteOffNum( count);

            return dto;

        }).collect(Collectors.toList());
        return new PageResult<ActivityInfoResDTO>(page.getPages(),page.getTotal(),list);
    }

    /**
     * 根据id查询优惠券活动
     *
     * @param id 优惠券活动id
     * @return 优惠券活动
     */
    @Override
    public ActivityInfoResDTO findById(Long id) {
        //根据id查询activity表
        Activity byId = this.getById(id);
        if(ObjectUtils.isNull(byId)){
            throw new ForbiddenOperationException("优惠券活动不存在");
        }
        ActivityInfoResDTO activityInfoResDTO = BeanUtil.toBean(byId, ActivityInfoResDTO.class);

        //查询coupon表统计当前活动领取数量
        Integer count = couponService.lambdaQuery()
                .eq(Coupon::getActivityId, id).count();
        activityInfoResDTO.setReceiveNum(count);
        // 查询coupon_write_off表统计当前活动核销数量
        Integer count1 = couponWriteOffService.lambdaQuery()
                .eq(CouponWriteOff::getActivityId, id)
                .count();
        activityInfoResDTO.setWriteOffNum(count1);

        return activityInfoResDTO;
    }

    /**
     * 撤销优惠券活动
     *
     * @param id 优惠券活动id
     */
    @Override
    public void revoke(Long id) {
        Activity activity = this.getById(id);
        if(ObjectUtils.isNull( activity)){
            throw new ForbiddenOperationException("优惠券活动不存在");
        }
        if(activity.getStatus() != NO_DISTRIBUTE.getStatus() &&
            activity.getStatus() != DISTRIBUTING.getStatus()){
            throw new ForbiddenOperationException("优惠券活动状态不允许撤销");
        }

        boolean flag = this.lambdaUpdate()
                .eq(Activity::getId, id)
                .in(Activity::getStatus, NO_DISTRIBUTE.getStatus(), DISTRIBUTING.getStatus())
                .set(Activity::getStatus, VOIDED.getStatus())
                .update();


        if(flag){
            couponService.lambdaUpdate()
                    .eq(Coupon::getActivityId, id)
                    .eq(Coupon::getStatus, CouponStatusEnum.NO_USE.getStatus())
                    .set(Coupon::getStatus, CouponStatusEnum.VOIDED.getStatus())//作废
                    .update();
        }
    }

    /**
     * 活动状态到期变更任务
     */
    @Override
    public void updateStatus() {
        //对于待生效的活动到达发放开始时间状态改为进行中
        this.lambdaUpdate()
                .eq(Activity::getStatus, NO_DISTRIBUTE.getStatus())//未发放
                .le(Activity::getDistributeStartTime,LocalDateTime.now())//当前时间小于开始时间
                .gt(Activity::getDistributeEndTime,LocalDateTime.now())//当前时间大于结束时间
                .set(Activity::getStatus, DISTRIBUTING.getStatus())//发放中
                .update();
        //对于待生效及进行中的活动到达发放结束时间状态改为已失效
        this.lambdaUpdate()
                .in(Activity::getStatus, NO_DISTRIBUTE.getStatus(), DISTRIBUTING.getStatus())
                .lt(Activity::getDistributeEndTime,LocalDateTime.now())
                .set(Activity::getStatus, ActivityStatusEnum.LOSE_EFFICACY.getStatus())
                .update();
    }

    /**
     * 预热活动缓存
     */
    @Override
    public void preHeat() {
        //1. 查询状态是待开始或者进行中，并且发放开始时间距离现在不足1个月的活动，按照开始时间升序排列
        //select * from activity where status in (1,2)  and distribute_start_time < 当前时间+1个月 order by distribute_start_time asc
        List<Activity> list = this.lambdaQuery()
                .in(Activity::getStatus,NO_DISTRIBUTE.getStatus(),DISTRIBUTING.getStatus())
                .lt(Activity::getDistributeStartTime,LocalDateTime.now().plusMonths(1))
                .orderByAsc(Activity::getDistributeStartTime)
                .list();
        if(CollUtil.isEmpty( list)){
            list = new ArrayList<>(); //防止缓存穿透
        }

        List<SeizeCouponInfoResDTO> seizeCouponInfoResDTOS = BeanUtil.copyToList(list, SeizeCouponInfoResDTO.class);
        String jsonStr = JsonUtils.toJsonStr(seizeCouponInfoResDTOS);

        redisTemplate.opsForValue().set(ACTIVITY_CACHE_LIST,jsonStr);

        //4. 将优惠券活动的库存从MySQL同步到Redis
        //4-1 对于待生效的活动更新库存
        list.stream().filter(e ->
                getStatus(e.getDistributeStartTime(), e.getDistributeEndTime(), e.getStatus()) == NO_DISTRIBUTE.getStatus()
        ).forEach(e ->
                redisTemplate.opsForHash().put(String.format(COUPON_RESOURCE_STOCK, e.getId() % 10), e.getId(), e.getStockNum())
        );

        //4-2 对于已生效的活动如果库存已经同步则不再同步
        list.stream().filter(e ->
                getStatus(e.getDistributeStartTime(), e.getDistributeEndTime(), e.getStatus()) == DISTRIBUTING.getStatus()
        ).forEach(e ->
                //只有库存不存在的情况下, 才要进行保存操作
                redisTemplate.opsForHash().putIfAbsent(String.format(COUPON_RESOURCE_STOCK, e.getId() % 10), e.getId(), e.getStockNum())
        );
    }

    /**
     * 查询抢购列表
     *
     * @param tabType 1:进行中 2:已结束
     * @return 抢购列表
     */
    @Override
    public List<SeizeCouponInfoResDTO> queryForListPage(Integer tabType) {
        String jsonStr = (String)redisTemplate.opsForValue().get(ACTIVITY_CACHE_LIST);
        if(StringUtils.isEmpty(jsonStr)){
            return List.of();
        }

        //2. 将查询到的JSON字符串转换为集合List<SeizeCouponInfoResDTO>
        List<SeizeCouponInfoResDTO> seizeCouponInfoResDTOS =
                JSON.parseArray(jsonStr, SeizeCouponInfoResDTO.class);
        if(CollUtil.isEmpty(seizeCouponInfoResDTOS)){
            return List.of();
        }

        //3. 根据tabType的值筛选符合条件的活动返回
       return seizeCouponInfoResDTOS.stream().filter(e -> {
            //获取活动状态
            int  status = getStatus(e.getDistributeStartTime(), e.getDistributeEndTime(), e.getStatus());
            if(tabType == 1){
                return status == DISTRIBUTING.getStatus();
            } else {
                return status == NO_DISTRIBUTE.getStatus();
            }
        }).map(e -> {
            e.setRemainNum(e.getStockNum());
            return e;
        }).collect(Collectors.toList());
    }

    /**
     * 根据id查询活动信息
     *
     * @param id 活动id
     */
    @Override
    public ActivityInfoResDTO getActivityInfoByIdFromCache(Long id) {
        //1. 缓存中获取活动信息
        String jsonString = (String) redisTemplate.opsForValue().get(ACTIVITY_CACHE_LIST);
        if (StringUtils.isEmpty(jsonString)) {
            return null;
        }

        //2. 字符串转换为集合
        List<ActivityInfoResDTO> activityInfoResDTOList = JSON.parseArray(jsonString, ActivityInfoResDTO.class);
        if (CollUtil.isEmpty(activityInfoResDTOList)) {
            return null;
        }

        //3. 过滤出指定id的活动
        return activityInfoResDTOList.stream()
                .filter(e -> e.getId().equals(id))
                .findFirst().orElse(null);
    }

    /**
     * 根据活动的目前状态、开始、结束时间 对比当前时间来获取到活动的真实状态
     * 1. 状态在待生效, 但是 活动开始时间 <=当前时间 < 活动结束时间  真实状态应该是 进行中
     * 2. 状态在待生效, 但是 活动结束时间 < 当前时间               真实状态应该是 已结束
     * 3. 状态在进行中, 但是 活动结束时间 < 当前时间               真实状态应该是 已结束
     * 4. 其它情况, 当前状态就是真实状态
     *
     * @param distributeStartTime 活动开始时间
     * @param distributeEndTime   活动结束时间
     * @param status              当前状态
     * @return 活动的真实状态
     */
    private int getStatus(LocalDateTime distributeStartTime, LocalDateTime distributeEndTime, Integer status) {
        if(NO_DISTRIBUTE.getStatus() == status && distributeStartTime.isBefore(DateUtils.now()) && distributeEndTime.isAfter(DateUtils.now())){
            //状态在待生效, 但是 活动开始时间<=当前时间<活动结束时间  真实状态应该是 进行中
            return DISTRIBUTING.getStatus();
        } else if (NO_DISTRIBUTE.getStatus() == status && distributeEndTime.isBefore(LocalDateTime.now())) {
            //状态在待生效, 但是 活动结束时间 < 当前时间               真实状态应该是 已结束
            return LOSE_EFFICACY.getStatus();
        } else if (DISTRIBUTING.getStatus() == status && distributeEndTime.isBefore(LocalDateTime.now())) {
            //状态在进行中, 但是 活动结束时间 < 当前时间               真实状态应该是 已结束
            return LOSE_EFFICACY.getStatus();
        }
        return status;
    }
}
