package com.a2v.server.controller;

import com.a2v.server.entity.OrderInfo;
import com.a2v.server.entity.Result;
import com.a2v.server.service.ExportService;
import com.a2v.server.service.OrderInfoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Slf4j
@RestController
@RequestMapping("/api/export")
@Tag(name = "Excel 导入导出")
public class ExportController {

    private final ExportService exportService;
    private final OrderInfoService orderInfoService;

    public ExportController(ExportService exportService, OrderInfoService orderInfoService) {
        this.exportService = exportService;
        this.orderInfoService = orderInfoService;
    }

    /**
     * 导出全部订单台账
     */
    @PreAuthorize("hasAnyRole('EDITOR','VIEWER','ADMIN')")
    @GetMapping("/excel")
    @Operation(summary = "导出全部订单台账")
    public void exportExcel(HttpServletResponse response) throws Exception {
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        String filename = "A2V生产进度_" + today + ".xlsx";
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition",
                "attachment;filename=" + URLEncoder.encode(filename, StandardCharsets.UTF_8));
        log.info("导出全部订单台账");
        exportService.exportOrders(response.getOutputStream());
    }

    /**
     * 导出单个订单的跟单明细
     */
    @PreAuthorize("hasAnyRole('EDITOR','VIEWER','ADMIN')")
    @GetMapping("/order/{orderId}")
    @Operation(summary = "导出单个订单跟单明细")
    public void exportOrderDetail(@PathVariable String orderId, HttpServletResponse response) throws Exception {
        OrderInfo order = orderInfoService.getOrderById(orderId);
        String contract = order != null ? order.getContract() : orderId;
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        String filename = "A2V跟单明细_" + contract + "_" + today + ".xlsx";
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition",
                "attachment;filename=" + URLEncoder.encode(filename, StandardCharsets.UTF_8));
        log.info("导出订单明细: orderId={}", orderId);
        exportService.exportOrderDetail(response.getOutputStream(), orderId);
    }

    /**
     * 导入订单台账 Excel
     */
    @PreAuthorize("hasAnyRole('EDITOR','ADMIN')")
    @PostMapping("/import")
    @Operation(summary = "导入订单台账 Excel")
    public Result<String> importExcel(@RequestParam("file") MultipartFile file) {
        log.info("导入 Excel: fileName={}, size={}", file.getOriginalFilename(), file.getSize());
        try {
            int count = exportService.importOrders(file.getInputStream());
            return Result.success("成功导入 " + count + " 条订单");
        } catch (Exception e) {
            log.error("导入 Excel 失败", e);
            return Result.error(500, "导入失败: " + e.getMessage());
        }
    }
}
