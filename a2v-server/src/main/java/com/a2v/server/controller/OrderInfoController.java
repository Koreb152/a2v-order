package com.a2v.server.controller;

import com.a2v.common.dto.OrderInfoDTO;
import com.a2v.common.vo.ChecklistItemVO;
import com.a2v.common.vo.OrderListVO;
import com.a2v.common.vo.OrderPageVO;
import com.a2v.server.entity.Result;
import com.a2v.server.service.ChecklistItemService;
import com.a2v.server.service.OrderInfoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/orders")
@Tag(name = "订单接口")
public class OrderInfoController {

    @Resource
    private OrderInfoService orderInfoService;

    @Resource
    private ChecklistItemService checklistItemService;

    /**
     * 台账列表（含筛选、搜索、排序、分页、CPA 派生字段与统计）
     */
    @PreAuthorize("hasAnyRole('EDITOR','VIEWER','ADMIN')")
    @GetMapping
    @Operation(summary = "获取台账列表")
    public Result<OrderPageVO> list(@RequestParam(defaultValue = "1") int page,
                                    @RequestParam(defaultValue = "10") int pageSize,
                                    @RequestParam(required = false) String status,
                                    @RequestParam(required = false) String keyword,
                                    @RequestParam(required = false) String category,
                                    @RequestParam(required = false) String region,
                                    @RequestParam(required = false) String rep,
                                    @RequestParam(required = false) String sortBy) {
        log.info("查询订单列表: page={}, size={}, keyword={}, status={}", page, pageSize, keyword, status);
        return Result.success(orderInfoService.pageOrder(
            page, pageSize, status, keyword, category, region, rep, sortBy));
    }

    /**
     * 新建订单
     */
    @PreAuthorize("hasAnyRole('EDITOR','ADMIN')")
    @PostMapping
    @Operation(summary = "新建订单")
    public Result<Boolean> create(@Validated @RequestBody OrderInfoDTO dto) {
        log.info("新建订单: contract={}, category={}, region={}", dto.getContract(), dto.getCategory(), dto.getRegion());
        Boolean ok = orderInfoService.addOrder(dto);
        return ok ? Result.success() : Result.error();
    }

    /**
     * 订单详情（含 CPA 派生字段）
     */
    @PreAuthorize("hasAnyRole('EDITOR','VIEWER','ADMIN')")
    @GetMapping("/{id}")
    @Operation(summary = "获取订单详情")
    public Result<OrderListVO> getById(@PathVariable String id) {
        log.info("查询订单详情: id={}", id);
        OrderListVO vo = orderInfoService.getOrderDetail(id);
        return vo != null ? Result.success(vo) : Result.error(404, "订单不存在");
    }

    /**
     * 更新订单
     */
    @PreAuthorize("hasAnyRole('EDITOR','ADMIN')")
    @PutMapping("/{id}")
    @Operation(summary = "更新订单")
    public Result<Boolean> update(@PathVariable String id,
                                  @Validated @RequestBody OrderInfoDTO dto) {
        log.info("更新订单: id={}", id);
        Boolean ok = orderInfoService.updateOrder(id, dto);
        return ok ? Result.success() : Result.error();
    }

    /**
     * 删除订单
     */
    @PreAuthorize("hasAnyRole('EDITOR','ADMIN')")
    @DeleteMapping("/{id}")
    @Operation(summary = "删除订单")
    public Result<Boolean> delete(@PathVariable String id) {
        log.info("删除订单: id={}", id);
        Boolean ok = orderInfoService.deleteOrder(id);
        return ok ? Result.success() : Result.error();
    }

    /**
     * 获取订单的跟单明细（合并模板字段）
     */
    @PreAuthorize("hasAnyRole('EDITOR','VIEWER','ADMIN')")
    @GetMapping("/{id}/checklist")
    @Operation(summary = "获取订单明细")
    public Result<List<ChecklistItemVO>> getChecklist(@PathVariable String id) {
        log.info("查询订单清单: id={}", id);
        List<ChecklistItemVO> items = checklistItemService.getItemsWithTemplate(id);
        return Result.success(items);
    }

    /**
     * 更新单条跟单明细（通过 itemNo 定位，含 BR-4 里程碑联动）
     */
    @PreAuthorize("hasAnyRole('EDITOR','ADMIN')")
    @PutMapping("/{id}/checklist/{itemNo}")
    @Operation(summary = "更新单条跟单明细")
    public Result<Boolean> updateChecklistItem(@PathVariable String id,
                                               @PathVariable int itemNo,
                                               @RequestBody Map<String, Object> body) {
        String status = (String) body.get("status");
        LocalDate actualDate = body.get("actualDate") != null
            ? LocalDate.parse(body.get("actualDate").toString()) : null;
        String remark = (String) body.get("remark");
        log.info("更新清单明细: orderId={}, itemNo={}, status={}", id, itemNo, status);
        Boolean ok = checklistItemService.updateItemByItemNo(id, itemNo, status, actualDate, remark);
        return ok ? Result.success() : Result.error();
    }
}
