package com.a2v.server.service.impl;

import cn.afterturn.easypoi.excel.ExcelExportUtil;
import cn.afterturn.easypoi.excel.ExcelImportUtil;
import cn.afterturn.easypoi.excel.entity.ExportParams;
import cn.afterturn.easypoi.excel.entity.ImportParams;
import cn.afterturn.easypoi.excel.entity.enmus.ExcelType;
import com.a2v.common.vo.ChecklistExportVO;
import com.a2v.common.vo.ChecklistItemVO;
import com.a2v.common.vo.OrderExcelVo;
import com.a2v.server.entity.ChecklistItem;
import com.a2v.server.entity.OrderInfo;
import com.a2v.server.excel.A2VExportStyler;
import com.a2v.server.mapper.OrderInfoMapper;
import com.a2v.server.service.ChecklistItemService;
import com.a2v.server.service.ExportService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
public class ExportServiceImpl implements ExportService {

    private final OrderInfoMapper orderInfoMapper;
    private final ChecklistItemService checklistItemService;
    private final CpaCalculatorImpl cpaCalculatorImpl;

    public ExportServiceImpl(OrderInfoMapper orderInfoMapper,
                             ChecklistItemService checklistItemService,
                             CpaCalculatorImpl cpaCalculatorImpl) {
        this.orderInfoMapper = orderInfoMapper;
        this.checklistItemService = checklistItemService;
        this.cpaCalculatorImpl = cpaCalculatorImpl;
    }

    /**
     * 导出全部订单台账（含完整 CPA 派生字段）
     */
    @Override
    public void exportOrders(OutputStream os) throws IOException {
        List<OrderInfo> orderInfos = orderInfoMapper.selectList(null);

        List<OrderExcelVo> list = new ArrayList<>();
        int idx = 1;
        for (OrderInfo order : orderInfos) {
            OrderExcelVo vo = new OrderExcelVo();
            // 基础字段
            vo.setIndex(idx++);
            vo.setContract(order.getContract());
            vo.setPo(order.getPo());
            vo.setCategory(order.getCategory());
            vo.setRegion(order.getRegion());
            vo.setFactory(order.getFactory());
            vo.setRep(order.getRep());
            vo.setQty(order.getQty());
            vo.setOrderDate(order.getOrderDate());
            vo.setShipDate(order.getShipDate());
            vo.setContainerNo(order.getContainerNo());
            vo.setForwarder(order.getForwarder());
            vo.setRemark(order.getRemark());

            // CPA 派生字段
            int cm = order.getCurrentMilestone() != null ? order.getCurrentMilestone() : 0;
            Long cpaVerId = order.getCpaVersionId();
            vo.setCurrentMilestoneName(cpaCalculatorImpl.calcCurrentMilestoneName(cm, cpaVerId));
            vo.setProgress(cpaCalculatorImpl.calcProgress(cm));
            vo.setNextMilestone(cpaCalculatorImpl.calcNextMilestone(cm, cpaVerId));
            LocalDate nextDate = cpaCalculatorImpl.calcNextPlanDate(order.getOrderDate(), cm, cpaVerId);
            vo.setNextPlanDate(nextDate);
            long days = nextDate != null ? cpaCalculatorImpl.calcDaysRemaining(nextDate) : 0;
            vo.setDaysRemaining(days);
            vo.setStatus(cpaCalculatorImpl.calcStatus(cm, days));
            vo.setPlanShipDate(cpaCalculatorImpl.calcPlanShipDate(order.getOrderDate(), cpaVerId));

            list.add(vo);
        }

        ExportParams params = new ExportParams("生产进度台账", "台账", ExcelType.XSSF);
        params.setStyle(A2VExportStyler.class);
        Workbook workbook = ExcelExportUtil.exportExcel(params, OrderExcelVo.class, list);
        beautify(workbook);
        try {
            workbook.write(os);
        } finally {
            workbook.close();
        }
    }

    /**
     * 导出单个订单的跟单明细（二段式：信息卡片 + 明细表格）
     */
    @Override
    public void exportOrderDetail(OutputStream os, String orderId) throws IOException {
        OrderInfo order = orderInfoMapper.selectById(orderId);
        if (order == null) {
            log.warn("导出明细失败, 订单不存在: id={}", orderId);
            return;
        }

        List<ChecklistItemVO> items = checklistItemService.getItemsWithTemplate(orderId);

        // 构建明细导出数据
        List<ChecklistExportVO> list = new ArrayList<>();
        for (ChecklistItemVO item : items) {
            ChecklistExportVO vo = new ChecklistExportVO();
            vo.setItemNo(item.getItemNo());
            vo.setStage(item.getStage());
            vo.setMilestone(item.getMilestone());
            vo.setCpaEn(item.getCpaEn());
            vo.setOwner(item.getOwner());
            vo.setPlanDate(item.getPlanDate());
            vo.setActualDate(item.getActualDate());
            vo.setStatus(item.getStatus());
            vo.setRemark(item.getRemark());
            list.add(vo);
        }

        // 用 EasyPOI 生成包含样式的工作簿
        ExportParams params = new ExportParams("", "明细", ExcelType.XSSF);
        params.setStyle(A2VExportStyler.class);
        XSSFWorkbook workbook = (XSSFWorkbook) ExcelExportUtil.exportExcel(params, ChecklistExportVO.class, list);
        Sheet sheet = workbook.getSheetAt(0);

        // 将 EasyPOI 生成的表格整体下移，为顶部信息卡片腾出空间
        // 卡片占 7 行：标题 + 空行 + 4 行信息 + 空行
        int cardHeight = 7;
        int lastRow = sheet.getLastRowNum();
        if (lastRow >= 0) {
            sheet.shiftRows(0, lastRow, cardHeight);
        }

        // 在顶部写入信息卡片
        A2VExportStyler styler = new A2VExportStyler(workbook);
        writeCardSection(sheet, workbook, styler, order);

        // 列宽
        int[] widths = {1500, 3000, 7000, 4500, 3000, 4000, 4000, 4000, 5500};
        for (int i = 0; i < widths.length; i++) {
            sheet.setColumnWidth(i, widths[i]);
        }

        try {
            workbook.write(os);
        } finally {
            workbook.close();
        }
    }

    /**
     * 在 sheet 顶部写入订单信息卡片区域（行 0~5，第 6 行为空行）
     */
    private void writeCardSection(Sheet sheet, XSSFWorkbook workbook, A2VExportStyler styler,
                                  OrderInfo order) {
        CellStyle titleStyle = styler.getTitleStyle((short) 0);
        CellStyle labelStyle = createLabelStyle(workbook);
        CellStyle valueStyle = createValueStyle(workbook);

        // 行 0：大标题（合并 A-I）
        Row titleRow = sheet.createRow(0);
        titleRow.setHeightInPoints(54);
        Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue("A2V 订单跟单进度表");
        titleCell.setCellStyle(titleStyle);
        sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 8));

        // 行 1：空行（已通过跳过 rowIdx=1 实现，createRow 会覆盖 shiftRows 后的残留行）

        // CPA 派生字段
        int cm = order.getCurrentMilestone() != null ? order.getCurrentMilestone() : 0;
        Long cpaVerId = order.getCpaVersionId();
        String milestoneName = cpaCalculatorImpl.calcCurrentMilestoneName(cm, cpaVerId);
        LocalDate planShipDate = cpaCalculatorImpl.calcPlanShipDate(order.getOrderDate(), cpaVerId);
        LocalDate nextDate = cpaCalculatorImpl.calcNextPlanDate(order.getOrderDate(), cm, cpaVerId);
        long daysRemaining = nextDate != null ? cpaCalculatorImpl.calcDaysRemaining(nextDate) : 0;
        String status = cpaCalculatorImpl.calcStatus(cm, daysRemaining);
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        // 行 2~5：卡片信息（每行 4 组标签-值对，占 8 列，第 9 列留空）
        String[][] cardRows = {
            {"合同号", nvl(order.getContract()), "PO", nvl(order.getPo()),
                "品类", nvl(order.getCategory()), "出口地区", nvl(order.getRegion())},
            {"工厂", nvl(order.getFactory()), "业务员", nvl(order.getRep()),
                "数量", order.getQty() != null ? String.valueOf(order.getQty()) : "",
                "下单日", order.getOrderDate() != null ? order.getOrderDate().format(dtf) : ""},
            {"客户PM", nvl(order.getPm()), "计划出货", planShipDate != null ? planShipDate.format(dtf) : "",
                "货代", nvl(order.getForwarder()), "船期", order.getShipDate() != null ? order.getShipDate().format(dtf) : ""},
            {"柜号", nvl(order.getContainerNo()), "当前进展", milestoneName,
                "整体状态", status, "", ""}
        };

        for (int r = 0; r < cardRows.length; r++) {
            Row row = sheet.createRow(2 + r);
            row.setHeightInPoints(30);
            String[] rowData = cardRows[r];
            for (int i = 0; i < rowData.length; i += 2) {
                int col = i / 2 * 2;
                Cell labelCell = row.createCell(col);
                labelCell.setCellValue(rowData[i]);
                labelCell.setCellStyle(labelStyle);
                Cell valueCell = row.createCell(col + 1);
                valueCell.setCellValue(rowData[i + 1]);
                valueCell.setCellStyle(valueStyle);
            }
        }
    }

    private static String nvl(String s) {
        return s != null ? s : "";
    }

    /**
     * 卡片标签样式：微软雅黑 11pt 加粗，浅灰底，右对齐
     */
    private CellStyle createLabelStyle(XSSFWorkbook workbook) {
        XSSFCellStyle style = workbook.createCellStyle();
        style.setFillForegroundColor(new XSSFColor(new byte[]{(byte) 0xE8, (byte) 0xEC, (byte) 0xF1}, null));
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.RIGHT);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        XSSFFont font = workbook.createFont();
        font.setFontName("微软雅黑");
        font.setBold(true);
        font.setFontHeightInPoints((short) 11);
        font.setColor(new XSSFColor(new byte[]{0x33, 0x33, 0x33}, null));
        style.setFont(font);
        return style;
    }

    /**
     * 卡片值样式：微软雅黑 11pt，白底，左对齐
     */
    private CellStyle createValueStyle(XSSFWorkbook workbook) {
        XSSFCellStyle style = workbook.createCellStyle();
        style.setAlignment(HorizontalAlignment.LEFT);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        XSSFFont font = workbook.createFont();
        font.setFontName("微软雅黑");
        font.setFontHeightInPoints((short) 11);
        font.setColor(new XSSFColor(new byte[]{0x33, 0x33, 0x33}, null));
        style.setFont(font);
        return style;
    }

    /**
     * 从 Excel 导入订单台账（兼容原始列名格式）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int importOrders(InputStream inputStream) throws Exception {
        ImportParams params = new ImportParams();
        params.setTitleRows(1);
        params.setHeadRows(1);
        params.setNeedSave(false);

        List<OrderExcelVo> list = ExcelImportUtil.importExcel(inputStream, OrderExcelVo.class, params);
        log.info("Excel 解析完成: {} 条", list.size());

        // debug: 打印前 2 条
//        for (int i = 0; i < Math.min(list.size(), 2); i++) {
//            OrderExcelVo v = list.get(i);
//            log.info("导入行{}: contract={}, po={}, category={}, region={}, orderDate={}, milestoneName={}",
//                i, v.getContract(), v.getPo(), v.getCategory(), v.getRegion(), v.getOrderDate(),
//                v.getCurrentMilestoneName());
//        }

        int count = 0;
        for (OrderExcelVo vo : list) {
            if (vo.getContract() == null || vo.getContract().isBlank()) {
                continue;
            }

            // 按合同号查重：存在则更新，不存在则新建
            OrderInfo existing = orderInfoMapper.selectOne(
                new LambdaQueryWrapper<OrderInfo>().eq(OrderInfo::getContract, vo.getContract()));

            Integer cmIdx = cpaCalculatorImpl.getMilestoneIndexByName(vo.getCurrentMilestoneName(), null);

            if (existing != null) {
                existing.setPo(vo.getPo());
                existing.setCategory(vo.getCategory());
                existing.setRegion(vo.getRegion());
                existing.setQty(vo.getQty());
                existing.setFactory(vo.getFactory());
                existing.setRep(vo.getRep());
                existing.setOrderDate(vo.getOrderDate());
                existing.setShipDate(vo.getShipDate() != null ? vo.getShipDate() : vo.getPlanShipDate());
                existing.setContainerNo(vo.getContainerNo());
                existing.setForwarder(vo.getForwarder());
                existing.setRemark(vo.getRemark());
                existing.setCurrentMilestone(cmIdx != null ? cmIdx : 0);

                orderInfoMapper.updateById(existing);

                // 删除旧明细后重新生成（里程可能已变）
                checklistItemService.remove(
                    new LambdaQueryWrapper<ChecklistItem>().eq(ChecklistItem::getOrderId, existing.getId()));
                checklistItemService.batchCreateItems(existing.getId());
                count++;
            } else {
                OrderInfo order = new OrderInfo();
                order.setId(UUID.randomUUID().toString().replace("-", "").substring(0, 8));
                order.setContract(vo.getContract());
                order.setPo(vo.getPo());
                order.setCategory(vo.getCategory());
                order.setRegion(vo.getRegion());
                order.setQty(vo.getQty());
                order.setFactory(vo.getFactory());
                order.setRep(vo.getRep());
                order.setOrderDate(vo.getOrderDate());
                order.setShipDate(vo.getShipDate() != null ? vo.getShipDate() : vo.getPlanShipDate());
                order.setContainerNo(vo.getContainerNo());
                order.setForwarder(vo.getForwarder());
                order.setRemark(vo.getRemark());
                order.setCurrentMilestone(cmIdx != null ? cmIdx : 0);
                order.setCpaVersionId(null);

                orderInfoMapper.insert(order);
                checklistItemService.batchCreateItems(order.getId());
                count++;
            }
        }

        log.info("Excel 导入完成: 实际导入 {} 条", count);
        return count;
    }

    /**
     * 导出后美化：设置行高 + 数据区奇偶行交替色
     */
    private void beautify(Workbook workbook) {
        Sheet sheet = workbook.getSheetAt(0);
        int lastRow = sheet.getLastRowNum();

        // 标题行高度
        if (lastRow >= 0) {
            Row titleRow = sheet.getRow(0);
            if (titleRow != null) {
                titleRow.setHeightInPoints(63);
            }
        }
        // 表头行高度
        if (lastRow >= 1) {
            Row headerRow = sheet.getRow(1);
            if (headerRow != null) {
                headerRow.setHeightInPoints(42);
            }
        }

        // 列宽微调：每列在当前基础上加 4 个单位
        for (int c = 0; c < 30; c++) {
            int cur = sheet.getColumnWidth(c);
            sheet.setColumnWidth(c, cur + 4 * 256);
        }

        // 数据行：奇偶交替背景色
        byte[] alt = {(byte) 0xF2, (byte) 0xF5, (byte) 0xF9};
        for (int i = 2; i <= lastRow; i++) {
            Row row = sheet.getRow(i);
            if (row == null) {
                continue;
            }
            row.setHeightInPoints(36);
            if (i % 2 == 0) {
                for (int c = 0; c < row.getLastCellNum(); c++) {
                    Cell cell = row.getCell(c);
                    if (cell == null) {
                        continue;
                    }
                    XSSFCellStyle even = (XSSFCellStyle) workbook.createCellStyle();
                    even.cloneStyleFrom(cell.getCellStyle());
                    even.setFillForegroundColor(new XSSFColor(alt, null));
                    even.setFillPattern(FillPatternType.SOLID_FOREGROUND);
                    cell.setCellStyle(even);
                }
            }
        }
    }
}
