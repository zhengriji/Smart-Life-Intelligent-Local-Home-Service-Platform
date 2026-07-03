package com.jzo2o.foundations.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.jzo2o.api.foundations.dto.response.ServeAggregationResDTO;
import com.jzo2o.api.publics.MapApi;
import com.jzo2o.common.expcetions.ForbiddenOperationException;
import com.jzo2o.common.model.PageResult;
import com.jzo2o.foundations.constants.RedisConstants;
import com.jzo2o.foundations.mapper.*;
import com.jzo2o.foundations.model.domain.*;
import com.jzo2o.foundations.model.dto.request.ServePageQueryReqDTO;
import com.jzo2o.foundations.model.dto.request.ServeUpsertReqDTO;
import com.jzo2o.foundations.model.dto.response.*;
import com.jzo2o.foundations.service.IServeService;
import com.jzo2o.mysql.utils.PageHelperUtils;
import javassist.NotFoundException;
import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.sort.SortOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 区域服务管理
 *
 * @author itcast
 * @create 2023/7/17 16:50
 **/
@Service
public class ServeServiceImpl extends ServiceImpl<ServeMapper, Serve> implements IServeService {

    private final ServeItemMapper serveItemMapper;
    private final RegionMapper regionMapper;

    @Autowired
    private ServeTypeMapper serveTypeMapper;

    @Autowired
    private ServeSyncMapper serveSyncMapper;

    @Autowired
    private RestHighLevelClient client;



    public ServeServiceImpl(ServeItemMapper serveItemMapper, RegionMapper regionMapper) {
        this.serveItemMapper = serveItemMapper;
        this.regionMapper = regionMapper;
    }

    /**
     * 分页查询
     *
     * @param reqDTO 查询参数
     * @return 服务信息分页结果
     */
    @Override
    public PageResult<ServeResDTO> findPage(ServePageQueryReqDTO reqDTO) {
        return PageHelperUtils.selectPage(reqDTO,
                () -> baseMapper.queryListByRegionId(reqDTO.getRegionId()));
    }

    /**
     * 新增服务信息
     *
     * @param dtolist 服务信息
     */
    @Transactional(rollbackFor = Exception.class)
    @Override
    public void add(List<ServeUpsertReqDTO> dtolist) {
        for (ServeUpsertReqDTO dto : dtolist) {
            ServeItem serveItem = serveItemMapper.selectById(dto.getServeItemId());
            if (ObjectUtil.isNull(serveItem) || serveItem.getActiveStatus() != 2) {
                throw new ForbiddenOperationException("服务项不存在或未激活");
            }

            Integer count = this.lambdaQuery()
                    .eq(Serve::getServeItemId, dto.getServeItemId())
                    .eq(Serve::getRegionId, dto.getRegionId())
                    .count();
            if (count > 0) {
                throw new ForbiddenOperationException("服务项已存在");
            }
            Serve bean = BeanUtil.toBean(dto, Serve.class);
            Region region = regionMapper.selectById(dto.getRegionId());
            if (ObjectUtil.isNotEmpty(region)) {
                bean.setCityCode(region.getCityCode());
            }
            baseMapper.insert(bean);
        }
    }

    /**
     * 删除服务信息
     *
     * @param id 服务信息id
     */
    @Override
    public void deleteById(Long id) {
        Serve serve = baseMapper.selectById(id);
        if (ObjectUtil.isNull(serve) || serve.getSaleStatus() != 0) {
            throw new ForbiddenOperationException("删除失败，当前区域服务不是草稿状态");
        }

        //删除
        baseMapper.deleteById(id);
    }

    /**
     * 上架服务信息
     *
     * @param id 服务信息id
     */
    @Override
    public void onSale(Long id) {
        Serve serve = baseMapper.selectById(id);
        //判断服务状态是否上架
        if (ObjectUtil.isNull(serve) || serve.getSaleStatus() == 2) {
            throw new ForbiddenOperationException("上架失败，当前服务已经上架");
        }
        //判断区域是否激活
        ServeItem serveItem = serveItemMapper.selectById(serve.getServeItemId());
        if (ObjectUtil.isNull(serveItem) || serveItem.getActiveStatus() != 2) {
            throw new ForbiddenOperationException("上架失败，当前服务项未激活");
        }

        serve.setSaleStatus(2);
        baseMapper.updateById(serve);

        addServeSync(id);
    }

    /**
     * 新增服务同步数据
     *
     * @param serveId 服务id
     */
    private void addServeSync(Long serveId) {
        //服务信息
        Serve serve = baseMapper.selectById(serveId);
        //区域信息
        Region region = regionMapper.selectById(serve.getRegionId());
        //服务项信息
        ServeItem serveItem = serveItemMapper.selectById(serve.getServeItemId());
        //服务类型
        ServeType serveType = serveTypeMapper.selectById(serveItem.getServeTypeId());

        ServeSync serveSync = new ServeSync();
        serveSync.setServeTypeId(serveType.getId());
        serveSync.setServeTypeName(serveType.getName());
        serveSync.setServeTypeIcon(serveType.getServeTypeIcon());
        serveSync.setServeTypeImg(serveType.getImg());
        serveSync.setServeTypeSortNum(serveType.getSortNum());

        serveSync.setServeItemId(serveItem.getId());
        serveSync.setServeItemIcon(serveItem.getServeItemIcon());
        serveSync.setServeItemName(serveItem.getName());
        serveSync.setServeItemImg(serveItem.getImg());
        serveSync.setServeItemSortNum(serveItem.getSortNum());
        serveSync.setUnit(serveItem.getUnit());
        serveSync.setDetailImg(serveItem.getDetailImg());
        serveSync.setPrice(serve.getPrice());

        serveSync.setCityCode(region.getCityCode());
        serveSync.setId(serve.getId());
        serveSync.setIsHot(serve.getIsHot());
        serveSyncMapper.insert(serveSync);
    }

    /**
     * 下架服务信息
     *
     * @param id 服务信息id
     */
    @Override
    public void offSale(Long id) {
        //判断服务状态是否下架
        Serve serve = baseMapper.selectById(id);
        if (ObjectUtil.isNull(serve) || serve.getSaleStatus() == 1) {
            throw new ForbiddenOperationException("下架失败，当前服务已经下架");
        }
        //判断区域是否激活
        ServeItem serveItem = serveItemMapper.selectById(serve.getServeItemId());
        if (ObjectUtil.isNull(serveItem) || serveItem.getActiveStatus() != 2) {
            throw new ForbiddenOperationException("下架失败，当前服务项未激活");
        }

        serve.setSaleStatus(1);
        baseMapper.updateById(serve);

        //删除服务同步数据
        serveSyncMapper.deleteById(id);
    }

    /**
     * 置顶服务信息
     *
     * @param id 服务信息id
     */
    @Override
    public void onHotbyID(Long id) {
        //判断服务状态是否下架
        Serve serve = baseMapper.selectById(id);
        if (ObjectUtil.isNull(serve) || serve.getSaleStatus() == 1) {
            throw new ForbiddenOperationException("下架失败，当前服务已经下架");
        }
        //判断区域是否激活
        ServeItem serveItem = serveItemMapper.selectById(serve.getServeItemId());
        if (ObjectUtil.isNull(serveItem) || serveItem.getActiveStatus() != 2) {
            throw new ForbiddenOperationException("下架失败，当前服务项未激活");
        }
        //判断服务是否已热门
        Integer isHot = serve.getIsHot();
        if (ObjectUtil.isNull(isHot) || isHot == 1) {
            throw new ForbiddenOperationException("热门失败，当前服务已是热门");
        }

        serve.setIsHot(1);
        baseMapper.updateById(serve);
    }

    /**
     * 取消置顶服务信息
     *
     * @param id 服务信息id
     */
    @Override
    public void offHotbyID(Long id) {
        //判断服务状态是否下架
        Serve serve = baseMapper.selectById(id);
        if (ObjectUtil.isNull(serve) || serve.getSaleStatus() == 1) {
            throw new ForbiddenOperationException("下架失败，当前服务已经下架");
        }
        //判断区域是否激活
        ServeItem serveItem = serveItemMapper.selectById(serve.getServeItemId());
        if (ObjectUtil.isNull(serveItem) || serveItem.getActiveStatus() != 2) {
            throw new ForbiddenOperationException("下架失败，当前服务项未激活");
        }
        //判断服务是否已热门
        Integer isHot = serve.getIsHot();
        if (ObjectUtil.isNull(isHot) || isHot == 0) {
            throw new ForbiddenOperationException("热门失败，当前服务已不是热门");
        }

        serve.setIsHot(0);
        baseMapper.updateById(serve);
    }

    /**
     * 一级服务列表
     *
     * @param regionId 区域id
     * @return 服务列表
     */
    @Caching(
            cacheable = {
                    //返回数据为空，则缓存空值30分钟，这样可以避免缓存穿透
                    @Cacheable(value = RedisConstants.CacheName.SERVE_ICON, key = "#regionId"
                            , unless = "#result.size() > 0", cacheManager = RedisConstants.CacheManager.THIRTY_MINUTES),

                    //返回值不为空，则永久缓存数据
                    @Cacheable(value = RedisConstants.CacheName.SERVE_ICON, key = "#regionId"
                            , unless = "#result.size() == 0", cacheManager = RedisConstants.CacheManager.FOREVER)

            }
    )
    @Override
    public List<ServeCategoryResDTO> firstPageServeList(Long regionId) {
        //区域进行检验
        Region region = regionMapper.selectById(regionId);
        if (ObjectUtil.isNull(region) || region.getActiveStatus() != 2) {
            return Collections.emptyList();
        }
        //查询指定上下架的服务分类及项目信息
        List<ServeCategoryResDTO> list = baseMapper.findListByRegionId(regionId);
        if (CollUtil.isEmpty(list)) {
            return Collections.emptyList();
        }

        //截取
        CollUtil.sub(list, 0, Math.min(list.size(), 2)); //服务类型类截取
        list.forEach(item ->
                //截取
                item.setServeResDTOList(CollUtil.sub(item.getServeResDTOList(), 0, Math.min(item.getServeResDTOList().size(), 4)))
        );
        return list;
    }

    /**
     * 热门服务列表
     *
     * @param regionId 区域id
     * @return 服务列表
     */
    @Caching(
            cacheable = {
                    //返回数据
                    @Cacheable(value = RedisConstants.CacheName.HOT_SERVE, key = "#regionId"
                            , unless = "#result.size() > 0", cacheManager = RedisConstants.CacheManager.THIRTY_MINUTES),
                    @Cacheable(value = RedisConstants.CacheName.HOT_SERVE, key = "#regionId",
                            unless = "#result.size() == 0", cacheManager = RedisConstants.CacheManager.FOREVER)
            }
    )
    @Override
    public List<ServeAggregationSimpleResDTO> hotServeList(Long regionId) {
        //区域进行检验
        Region region = regionMapper.selectById(regionId);
        if (ObjectUtil.isNull(region) || region.getActiveStatus() != 2) {
            return Collections.emptyList();
        }
        //查询热门服务项目
        return baseMapper.findServeListByRegionId(regionId);
    }

    /**
     * 服务详情
     *
     * @param id 服务id
     * @return 服务详情
     */
    @Override
    public ServeAggregationSimpleResDTO serveDetail(Long id) {
        Serve serve = baseMapper.selectById(id);
        if (ObjectUtil.isNull(serve)) {
            throw new ForbiddenOperationException("服务不存在");
        }

        //根据服务id查询服务详情
        ServeItem serveItem = serveItemMapper.selectById(serve.getServeItemId());
        if (ObjectUtil.isNull(serveItem)) {
            throw new ForbiddenOperationException("服务不存在");
        }

        //将两个部分聚合
        ServeAggregationSimpleResDTO dto = BeanUtil.copyProperties(serve, ServeAggregationSimpleResDTO.class);
        dto.setServeItemName(serveItem.getName());
        dto.setServeItemImg(serveItem.getImg());
        dto.setDetailImg(serveItem.getDetailImg());
        dto.setUnit(serveItem.getUnit());

        return dto;
    }

    /**
     * 服务分类列表
     *
     * @param regionId 区域id
     * @return 服务分类列表
     */
    @Override
    public List<ServeAggregationTypeSimpleResDTO> serveTypeList(Long regionId) {
        //区域进行检验
        Region region = regionMapper.selectById(regionId);
        if (ObjectUtil.isNull(region) || region.getActiveStatus() != 2) {
            return Collections.emptyList();
        }
        //查询查询当前区域上下架的服务分类
        return baseMapper.findServeTypeListByRegionId(regionId);
    }

    /**
     * 服务搜索
     *
     * @param cityCode    城市编码
     * @param keyword     关键词
     * @param serveTypeId 服务类型id
     * @return 服务列表
     */
    @Override
    public List<ServeSimpleResDTO> search(String cityCode, String keyword, Long serveTypeId) {
        //创建请求对象
        SearchRequest request = new SearchRequest("serve_aggregation");
        //封装请求参数
        BoolQueryBuilder boolQuery = QueryBuilders.boolQuery();
        //城市编码
        boolQuery.must(QueryBuilders.termQuery("city_code", cityCode));
        //服务类型Id
        if (serveTypeId != null) {
            boolQuery.must(QueryBuilders.termQuery("serve_type_id", serveTypeId));
        }
        //关键词
        if (StrUtil.isNotEmpty(keyword)) {
            boolQuery.must(QueryBuilders.multiMatchQuery(keyword, "serve_item_name", "serve_type_name"));
        }
        request.source().query(boolQuery);//查询条件
        request.source().sort("serve_item_sort_num", SortOrder.ASC); //排序
        SearchResponse search = null;
        //执行请求
        try {
            search = client.search(request, RequestOptions.DEFAULT);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        //处理返回结果
        if (search.getHits().getTotalHits().value == 0) {
            return List.of();
        }
        return Arrays.stream(search.getHits().getHits())
                .map(e -> JSONUtil.toBean(e.getSourceAsString(), ServeSimpleResDTO.class))
                .collect(Collectors.toList());
    }

    /**
     * 服务详情
     *
     * @param id 服务id
     * @return 服务详情
     */
    @Override
    public ServeAggregationResDTO findServeDetailById(Long id) {
        return baseMapper.findServeDetailById(id);
    }
}