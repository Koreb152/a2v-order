package com.a2v.server.service.impl;

import com.a2v.server.entity.MilestoneConfig;
import com.a2v.server.entity.OrderInfo;
import com.a2v.server.exception.BusinessException;
import com.a2v.server.mapper.MilestoneConfigMapper;
import com.a2v.server.mapper.OrderInfoMapper;
import com.a2v.server.service.MilestoneService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class MilestoneServiceImpl extends ServiceImpl<MilestoneConfigMapper, MilestoneConfig>
    implements MilestoneService {

    @Autowired
    public OrderInfoMapper orderInfoMapper;

    /**
     * 获取全部里程碑配置（按 idx 升序）
     */
    @Override
    public List<MilestoneConfig> getAllConfigs() {
        return list(new LambdaQueryWrapper<MilestoneConfig>()
            .orderByAsc(MilestoneConfig::getIdx));
    }

    /**
     * 更新单个里程碑的偏移天数
     */
    @Override
    public MilestoneConfig updateOffsetDay(int id, Integer offsetDays) {
        if (offsetDays == null || offsetDays < 0) {
            throw new BusinessException(400, "偏移天数不能为空或负数");
        }
        LambdaUpdateWrapper<MilestoneConfig> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        lambdaUpdateWrapper.set(MilestoneConfig::getOffsetDays, offsetDays)
            .eq(MilestoneConfig::getId, id);
        update(lambdaUpdateWrapper);
        MilestoneConfig config = getById((long) id);
        log.info("更新里程碑偏移: id={}, offsetDays={}", id, offsetDays);
        return config;
    }

    /**
     * 触发全量重算——修改偏移后调用，重新计算所有订单的下一节点/状态
     * 只有shipDate需要重新计算，其他字段都是在Cpa自动计算
     */
    @Override
    public List<MilestoneConfig> recalculate() {
        // 1.获取当前最新字段
        List<MilestoneConfig> configs = getAllConfigs();

        // 2.查出所有未完成的任务（cm<8）
        List<OrderInfo> orders = orderInfoMapper.selectList(
            new LambdaQueryWrapper<OrderInfo>()
                .lt(OrderInfo::getCurrentMilestone, 8)
        );

        // 3.逐个重新计算shipDate
        int count = 0;
        for (OrderInfo order : orders) {
            Integer shipOffset = configs.stream()
                .filter(f -> f.getIdx() == 8).findFirst()
                .map(MilestoneConfig::getOffsetDays).orElse(null);
            if (shipOffset != null && order.getOrderDate() != null) {
                order.setShipDate(order.getOrderDate().plusDays(shipOffset));
                orderInfoMapper.updateById(order);
                count++;
            }
        }
        log.info("全量重算完成: 更新 {} 个订单的 shipDate", count);
        return configs;
    }


}
