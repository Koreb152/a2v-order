package com.a2v.server.service.impl;

import com.a2v.server.entity.MilestoneConfig;
import com.a2v.server.service.CpaCalculatorService;
import com.a2v.server.service.MilestoneService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * CPA 关键路径计算器，根据下单日、当前里程碑和里程碑配置计算订单的派生字段。
 * 所有方法均为纯计算，不修改数据库。
 */
@Component
public class CpaCalculatorImpl implements CpaCalculatorService {

    @Autowired
    private MilestoneService milestoneConfigService;

    /**
     * 获取当前里程碑名称
     */
    @Override
    public String calcCurrentMilestoneName(int cm) {
        List<MilestoneConfig> configs = milestoneConfigService.getAllConfigs();
        return configs.stream()
            .filter(c -> c.getIdx() == cm)
            .findFirst()
            .map(MilestoneConfig::getName)
            .orElse("未开始");
    }

    /**
     * 根据里程碑名称反查索引
     */
    @Override
    public Integer getMilestoneIndexByName(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        List<MilestoneConfig> configs = milestoneConfigService.getAllConfigs();
        return configs.stream()
            .filter(c -> name.equals(c.getName()))
            .findFirst()
            .map(MilestoneConfig::getIdx)
            .orElse(null);
    }

    /**
     * 计算下一节点名称（cm < 8 时取 configs[cm+1]）
     */
    @Override
    public String calcNextMilestone(int cm) {
        if (cm >= 8) {
            return "已完成";
        }
        List<MilestoneConfig> configs = milestoneConfigService.getAllConfigs();
        return configs.stream()
            .filter(c -> c.getIdx() == cm + 1)
            .findFirst()
            .map(MilestoneConfig::getName)
            .orElse("未知");
    }

    /**
     * 计算下一节点计划日期 = orderDate + offset(cm+1)
     */
    @Override
    public LocalDate calcNextPlanDate(LocalDate orderDate, int cm) {
        if (cm >= 8) {
            return null;
        }
        List<MilestoneConfig> configs = milestoneConfigService.getAllConfigs();
        Integer offsetDays = configs.stream()
            .filter(c -> c.getIdx() == cm + 1)
            .findFirst()
            .map(MilestoneConfig::getOffsetDays)
            .orElse(null);
        if (offsetDays == null || orderDate == null) {
            return null;
        }
        return orderDate.plusDays(offsetDays);
    }

    /**
     * 计算距今天数 = nextPlanDate - today
     */
    @Override
    public long calcDaysRemaining(LocalDate nextPlanDate) {
        if (nextPlanDate == null) {
            return 0;
        }
        return ChronoUnit.DAYS.between(LocalDate.now(), nextPlanDate);
    }

    /**
     * 状态判定（BR-2）：
     * cm >= 8 → COMPLETED | cm == 0 → NOT_STARTED | days < 0 → DELAYED |
     * 0 ≤ days ≤ 7 → URGENT | days > 7 → RUNNING
     */
    @Override
    public String calcStatus(int cm, long daysRemaining) {
        if (cm >= 8) {
            return "COMPLETED";
        }
        if (cm == 0) {
            return "NOT_STARTED";
        }
        if (daysRemaining < 0) {
            return "DELAYED";
        }
        if (daysRemaining <= 7) {
            return "URGENT";
        }
        return "RUNNING";
    }

    /**
     * 计算完成进度 = cm / 8
     */
    @Override
    public BigDecimal calcProgress(int cm) {
        return BigDecimal.valueOf(cm)
            .divide(BigDecimal.valueOf(8), 3, RoundingMode.HALF_UP);
    }

    /**
     * 计算计划出货日 = orderDate + offset(idx=8)
     */
    @Override
    public LocalDate calcPlanShipDate(LocalDate orderDate) {
        if (orderDate == null) {
            return null;
        }
        List<MilestoneConfig> configs = milestoneConfigService.getAllConfigs();
        Integer offsetDays = configs.stream()
            .filter(c -> c.getIdx() == 8)//找到最晚的日期
            .findFirst()
            .map(MilestoneConfig::getOffsetDays)
            .orElse(null);
        if (offsetDays == null) {
            return null;
        }
        return orderDate.plusDays(offsetDays);
    }
}
