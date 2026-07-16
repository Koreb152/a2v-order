package com.a2v.server.controller;

import com.a2v.server.entity.MilestoneConfig;
import com.a2v.server.entity.Result;
import com.a2v.server.service.MilestoneService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/milestones")
@Tag(name = "里程碑接口")
public class MilestoneController {

    private final MilestoneService milestoneService;

    public MilestoneController(MilestoneService milestoneService) {
        this.milestoneService = milestoneService;
    }

    /**
     * 获取 9 个里程碑配置（索引 0~8）
     */
    @GetMapping
    @Operation(summary = "获取里程碑配置")
    public Result<List<MilestoneConfig>> getAllMilestoneConfig() {
        log.info("查询全部里程碑配置");
        return Result.success(milestoneService.getAllConfigs());
    }

    /**
     * 更新单个里程碑的偏移天数
     */
    @PreAuthorize("hasAnyRole('ADMIN','EDITOR')")
    @PutMapping("/{id}")
    @Operation(summary = "更新偏移天数")
    public Result<MilestoneConfig> updateMilestoneConfig(@PathVariable int id,
                                                         @RequestBody MilestoneConfig milestoneConfig) {
        log.info("更新里程碑偏移: id={}, offsetDays={}", id, milestoneConfig.getOffsetDays());
        return Result.success(milestoneService.updateOffsetDay(id, milestoneConfig.getOffsetDays()));
    }

    /**
     * 触发全量重算——修改偏移后调用，重新计算所有订单的下一节点/状态
     */
    @PostMapping("/recalculate")
    @PreAuthorize("hasAnyRole('ADMIN','EDITOR')")
    @Operation(summary = "全量重算")
    public Result<List<MilestoneConfig>> recalculateMilestone() {
        log.info("触发全量重算");
        return Result.success(milestoneService.recalculate());
    }
}
