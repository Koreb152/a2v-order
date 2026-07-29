package com.a2v.server.controller;

import com.a2v.server.entity.CpaVersion;
import com.a2v.server.entity.Result;
import com.a2v.server.service.CpaVersionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/cpa-versions")
@Tag(name = "CPA 版本管理")
public class CpaVersionController {

    private final CpaVersionService cpaVersionService;

    public CpaVersionController(CpaVersionService cpaVersionService) {
        this.cpaVersionService = cpaVersionService;
    }

    @GetMapping
    @Operation(summary = "获取 CPA 版本列表")
    public Result<List<CpaVersion>> list() {
        return Result.success(cpaVersionService.listAll());
    }

    @GetMapping("/{id}")
    @Operation(summary = "获取 CPA 版本详情（含里程碑）")
    public Result<CpaVersion> getById(@PathVariable Long id) {
        return Result.success(cpaVersionService.getWithMilestones(id));
    }

    @PreAuthorize("hasAnyRole('ADMIN','EDITOR')")
    @PostMapping
    @Operation(summary = "创建 CPA 版本")
    public Result<CpaVersion> create(@RequestBody CpaVersion version) {
        return Result.success(cpaVersionService.saveVersion(version));
    }

    @PreAuthorize("hasAnyRole('ADMIN','EDITOR')")
    @PutMapping("/{id}")
    @Operation(summary = "更新 CPA 版本（含里程碑，并触发关联订单重算）")
    public Result<CpaVersion> update(@PathVariable Long id, @RequestBody CpaVersion version) {
        version.setId(id);
        return Result.success(cpaVersionService.saveVersion(version));
    }

    @PreAuthorize("hasAnyRole('ADMIN','EDITOR')")
    @DeleteMapping("/{id}")
    @Operation(summary = "删除 CPA 版本")
    public Result<Void> delete(@PathVariable Long id) {
        cpaVersionService.deleteVersion(id);
        return Result.success(null);
    }

    @PreAuthorize("hasAnyRole('ADMIN','EDITOR')")
    @PostMapping("/{id}/recalculate")
    @Operation(summary = "手动触发 CPA 版本重算")
    public Result<Void> recalculate(@PathVariable Long id) {
        // saveVersion handles recalculation; we can call save without changes
        CpaVersion version = cpaVersionService.getById(id);
        if (version != null) {
            cpaVersionService.saveVersion(version);
        }
        return Result.success(null);
    }
}
