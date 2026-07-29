package com.a2v.server.service.impl;

import com.a2v.server.entity.CpaMilestone;
import com.a2v.server.service.CpaCalculatorService;
import com.a2v.server.service.CpaVersionService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
public class CpaCalculatorImpl implements CpaCalculatorService {

    private static final int MAX_MILESTONE_IDX = 8;

    private final CpaVersionService cpaVersionService;

    public CpaCalculatorImpl(CpaVersionService cpaVersionService) {
        this.cpaVersionService = cpaVersionService;
    }

    private List<CpaMilestone> getMilestones(Long cpaVersionId) {
        Long vid = (cpaVersionId != null) ? cpaVersionId : cpaVersionService.getDefaultVersionId();
        return cpaVersionService.getMilestonesByVersionId(vid);
    }

    @Override
    public String calcCurrentMilestoneName(int cm, Long cpaVersionId) {
        List<CpaMilestone> ms = getMilestones(cpaVersionId);
        return ms.stream()
            .filter(c -> c.getIdx() == cm)
            .findFirst()
            .map(CpaMilestone::getName)
            .orElse("未开始");
    }

    @Override
    public Integer getMilestoneIndexByName(String name, Long cpaVersionId) {
        if (name == null || name.isBlank()) {
            return null;
        }
        List<CpaMilestone> ms = getMilestones(cpaVersionId);
        return ms.stream()
            .filter(c -> name.equals(c.getName()))
            .findFirst()
            .map(CpaMilestone::getIdx)
            .orElse(null);
    }

    @Override
    public String calcNextMilestone(int cm, Long cpaVersionId) {
        if (cm >= MAX_MILESTONE_IDX) {
            return "已完成";
        }
        List<CpaMilestone> ms = getMilestones(cpaVersionId);
        return ms.stream()
            .filter(c -> c.getIdx() == cm + 1)
            .findFirst()
            .map(CpaMilestone::getName)
            .orElse("未知");
    }

    @Override
    public LocalDate calcNextPlanDate(LocalDate orderDate, int cm, Long cpaVersionId) {
        if (cm >= MAX_MILESTONE_IDX) {
            return null;
        }
        List<CpaMilestone> ms = getMilestones(cpaVersionId);
        Integer offsetDays = ms.stream()
            .filter(c -> c.getIdx() == cm + 1)
            .findFirst()
            .map(CpaMilestone::getOffsetDays)
            .orElse(null);
        if (offsetDays == null || orderDate == null) {
            return null;
        }
        return orderDate.plusDays(offsetDays);
    }

    @Override
    public long calcDaysRemaining(LocalDate nextPlanDate) {
        if (nextPlanDate == null) {
            return 0;
        }
        return ChronoUnit.DAYS.between(LocalDate.now(), nextPlanDate);
    }

    @Override
    public String calcStatus(int cm, long daysRemaining) {
        if (cm >= MAX_MILESTONE_IDX) {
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

    @Override
    public BigDecimal calcProgress(int cm) {
        return BigDecimal.valueOf(cm)
            .divide(BigDecimal.valueOf(MAX_MILESTONE_IDX), 3, RoundingMode.HALF_UP);
    }

    @Override
    public LocalDate calcPlanShipDate(LocalDate orderDate, Long cpaVersionId) {
        if (orderDate == null) {
            return null;
        }
        List<CpaMilestone> ms = getMilestones(cpaVersionId);
        Integer offsetDays = ms.stream()
            .filter(c -> c.getIdx() == MAX_MILESTONE_IDX)
            .findFirst()
            .map(CpaMilestone::getOffsetDays)
            .orElse(null);
        if (offsetDays == null) {
            return null;
        }
        return orderDate.plusDays(offsetDays);
    }
}
