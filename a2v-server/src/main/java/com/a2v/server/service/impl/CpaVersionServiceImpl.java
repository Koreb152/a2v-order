package com.a2v.server.service.impl;

import com.a2v.server.entity.ChecklistItem;
import com.a2v.server.entity.CpaMilestone;
import com.a2v.server.entity.CpaVersion;
import com.a2v.server.entity.OrderInfo;
import com.a2v.server.exception.BusinessException;
import com.a2v.server.mapper.CpaMilestoneMapper;
import com.a2v.server.mapper.CpaVersionMapper;
import com.a2v.server.mapper.OrderInfoMapper;
import com.a2v.server.service.CpaVersionService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
public class CpaVersionServiceImpl extends ServiceImpl<CpaVersionMapper, CpaVersion>
    implements CpaVersionService {

    private static final int SHIP_MILESTONE_IDX = 8;

    private final CpaMilestoneMapper cpaMilestoneMapper;
    private final OrderInfoMapper orderInfoMapper;
    private final ChecklistItemServiceImpl checklistItemService;

    public CpaVersionServiceImpl(CpaMilestoneMapper cpaMilestoneMapper,
                                 OrderInfoMapper orderInfoMapper,
                                 ChecklistItemServiceImpl checklistItemService) {
        this.cpaMilestoneMapper = cpaMilestoneMapper;
        this.orderInfoMapper = orderInfoMapper;
        this.checklistItemService = checklistItemService;
    }

    @Override
    public List<CpaVersion> listAll() {
        return list(new LambdaQueryWrapper<CpaVersion>().orderByDesc(CpaVersion::getIsDefault));
    }

    // 将里程碑存入缓存
    @Override
    public CpaVersion getWithMilestones(Long versionId) {
        CpaVersion version = getById(versionId);
        if (version == null) {
            throw new BusinessException("CPA 版本不存在");
        }
        List<CpaMilestone> milestones = cpaMilestoneMapper.selectList(
            new LambdaQueryWrapper<CpaMilestone>()
                .eq(CpaMilestone::getVersionId, versionId)
                .orderByAsc(CpaMilestone::getIdx));
        version.setMilestones(milestones);
        return version;
    }

    // 从缓存获取里程碑
    @Override
    @Cacheable(value = "cpaMilestones", key = "#versionId")
    public List<CpaMilestone> getMilestonesByVersionId(Long versionId) {
        return cpaMilestoneMapper.selectList(
            new LambdaQueryWrapper<CpaMilestone>()
                .eq(CpaMilestone::getVersionId, versionId)
                .orderByAsc(CpaMilestone::getIdx));
    }

    // 从缓存获取默认版本ID
    @Override
    @Cacheable(value = "defaultVersionId", key = "'default'")
    public Long getDefaultVersionId() {
        CpaVersion def = getOne(new LambdaQueryWrapper<CpaVersion>()
            .eq(CpaVersion::getIsDefault, 1));
        if (def == null) {
            def = getOne(new LambdaQueryWrapper<CpaVersion>()
                .orderByAsc(CpaVersion::getId).last("LIMIT 1"));
        }
        if (def == null) {
            throw new BusinessException("系统中无可用 CPA 版本");
        }
        return def.getId();
    }

    // 新增版本时将缓存删除
    @Override
    @Transactional(rollbackFor = Exception.class)
    @Caching(evict = {
        @CacheEvict(value = "cpaMilestones", key = "#version.id", condition = "#version.id != null"),
        @CacheEvict(value = "cpaVersions", allEntries = true),
        @CacheEvict(value = "defaultVersionId", allEntries = true)
    }) // Spring Cache 在修改数据之后将原来旧数据的缓存删除
    public CpaVersion saveVersion(CpaVersion version) {
        boolean isNew = version.getId() == null;
        log.info("saveVersion: isNew={}, name={}, milestones={}", isNew, version.getName(),
            version.getMilestones() != null ? version.getMilestones().size() : "null");

        if (isNew) {
            save(version);
            log.info("创建 CPA 版本: id={}, name={}", version.getId(), version.getName());
        } else {
            updateById(version);
            cpaMilestoneMapper.delete(new LambdaQueryWrapper<CpaMilestone>()
                .eq(CpaMilestone::getVersionId, version.getId()));
            log.info("更新 CPA 版本: id={}, name={}", version.getId(), version.getName());
        }

        if (version.getMilestones() != null) {
            for (CpaMilestone m : version.getMilestones()) {
                m.setId(null);
                m.setVersionId(version.getId());
                cpaMilestoneMapper.insert(m);
            }
            log.info("插入 {} 条里程碑: versionId={}", version.getMilestones().size(), version.getId());
        } else {
            log.warn("里程碑数据为空, 未插入: versionId={}", version.getId());
        }

        // 重算关联订单（非新建时才触发，新建时还没有关联订单）
        if (!isNew) {
            recalculateOrdersByVersion(version.getId());
        }

        return version;
    }

    // 删除版本时将缓存删除
    @Override
    @Transactional(rollbackFor = Exception.class)
    @Caching(evict = {
        @CacheEvict(value = "cpaMilestones", key = "#versionId"),
        @CacheEvict(value = "cpaVersions", allEntries = true),
        @CacheEvict(value = "defaultVersionId", allEntries = true)
    })
    public void deleteVersion(Long versionId) {
        CpaVersion version = getById(versionId);
        if (version == null) {
            throw new BusinessException("CPA 版本不存在");
        }
        if (version.getIsDefault() != null && version.getIsDefault() == 1) {
            throw new BusinessException("不能删除默认 CPA 版本");
        }

        Long defaultId = getDefaultVersionId();
        // 将该版本下的所有订单迁至默认版本
        List<OrderInfo> orders = orderInfoMapper.selectList(
            new LambdaQueryWrapper<OrderInfo>().eq(OrderInfo::getCpaVersionId, versionId));
        for (OrderInfo o : orders) {
            o.setCpaVersionId(defaultId);
            orderInfoMapper.updateById(o);
        }
        log.info("将 {} 个订单从 CPA 版本 {} 迁至默认版本 {}", orders.size(), versionId, defaultId);

        removeById(versionId);
        log.info("删除 CPA 版本: id={}", versionId);
    }

    /**
     * 重算指定 CPA 版本下所有订单的 ship_date 和 checklist_item.plan_date
     */
    private void recalculateOrdersByVersion(Long versionId) {
        List<CpaMilestone> milestones = getMilestonesByVersionId(versionId);
        Integer shipOffset = milestones.stream()
            .filter(m -> m.getIdx() == SHIP_MILESTONE_IDX)
            .findFirst()
            .map(CpaMilestone::getOffsetDays)
            .orElse(null);

        List<OrderInfo> orders = orderInfoMapper.selectList(
            new LambdaQueryWrapper<OrderInfo>().eq(OrderInfo::getCpaVersionId, versionId));

        int shipCount = 0;
        int planCount = 0;

        for (OrderInfo order : orders) {
            // 重算未完成订单的 ship_date
            int cm = order.getCurrentMilestone() != null ? order.getCurrentMilestone() : 0;
            if (cm < 8 && shipOffset != null && order.getOrderDate() != null) {
                order.setShipDate(order.getOrderDate().plusDays(shipOffset));
                orderInfoMapper.updateById(order);
                shipCount++;
            }

            // 重算 checklist_item.plan_date
            List<ChecklistItem> items = checklistItemService.getItemsByOrderId(order.getId());
            for (ChecklistItem item : items) {
                item.setPlanDate(null);
                checklistItemService.updateById(item);
            }
            // 重新批量生成 plan_date
            checklistItemService.regeneratePlanDates(order.getId());
            planCount++;
        }

        log.info("CPA 版本重算完成: versionId={}, 更新 {} 个订单 shipDate, {} 个订单 planDate",
            versionId, shipCount, planCount);
    }
}
