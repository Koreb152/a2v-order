package com.a2v.server.service.impl;

import cn.afterturn.easypoi.excel.ExcelExportUtil;
import cn.afterturn.easypoi.excel.ExcelImportUtil;
import cn.afterturn.easypoi.excel.entity.ExportParams;
import cn.afterturn.easypoi.excel.entity.ImportParams;
import cn.afterturn.easypoi.excel.entity.enmus.ExcelType;
import com.a2v.common.vo.ChecklistExportVO;
import com.a2v.common.vo.ChecklistItemVO;
import com.a2v.common.vo.OrderExcelVo;
import com.a2v.server.entity.OrderInfo;
import com.a2v.server.mapper.OrderInfoMapper;
import com.a2v.server.service.ChecklistItemService;
import com.a2v.server.service.CpaCalculator;
import com.a2v.server.service.ExportService;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Workbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
public class ExportServiceImpl implements ExportService {

    private final OrderInfoMapper orderInfoMapper;
    private final ChecklistItemService checklistItemService;
    private final CpaCalculator cpaCalculator;

    public ExportServiceImpl(OrderInfoMapper orderInfoMapper,
                             ChecklistItemService checklistItemService,
                             CpaCalculator cpaCalculator) {
        this.orderInfoMapper = orderInfoMapper;
        this.checklistItemService = checklistItemService;
        this.cpaCalculator = cpaCalculator;
    }

    /**
     * 导出全部订单台账
     */
    @Override
    public void exportOrders(OutputStream os) throws IOException {
        // 获取orderInfo
        List<OrderInfo> orderInfos = orderInfoMapper.selectList(null);

        List<OrderExcelVo> list = new ArrayList<>();
        int idx = 1;
        // 自定义序号与状态，转为VO
        for (OrderInfo order : orderInfos) {
            OrderExcelVo vo = new OrderExcelVo();
            vo.setIndex(idx++);
            vo.setContract(order.getContract());
            vo.setPo(order.getPo());
            vo.setCategory(order.getCategory());
            vo.setRegion(order.getRegion());
            vo.setProduct(order.getProduct());
            vo.setQty(order.getQty());
            vo.setFactory(order.getFactory());
            vo.setRep(order.getRep());
            vo.setOrderDate(order.getOrderDate());
            vo.setShipDate(order.getShipDate());
            vo.setCurrentMilestone(order.getCurrentMilestone());
            vo.setStatus(determineStatus(order)); //状态
            list.add(vo);
        }

        // 导出Excel
        ExportParams params = new ExportParams("订单台账", "台账", ExcelType.XSSF);
        Workbook workbook = ExcelExportUtil.exportExcel(params, OrderExcelVo.class, list);
        try {
            workbook.write(os);
        } finally {
            workbook.close();
        }
    }

    /**
     * 导出单个订单的跟单明细（合并模板字段）
     */
    @Override
    public void exportOrderDetail(OutputStream os, String orderId) throws IOException {
        // 获取订单详情
        OrderInfo order = orderInfoMapper.selectById(orderId);
        if (order == null) {
            log.warn("导出明细失败, 订单不存在: id={}", orderId);
            return;
        }

        // 获取当前订单的跟单明细
        List<ChecklistItemVO> items = checklistItemService.getItemsWithTemplate(orderId);

        // 转为VO
        List<ChecklistExportVO> list = new ArrayList<>();
        for (ChecklistItemVO item : items) {
            ChecklistExportVO vo = new ChecklistExportVO();
            vo.setItemNo(item.getItemNo());
            vo.setStage(item.getStage());
            vo.setMilestone(item.getMilestone());
            vo.setOwner(item.getOwner());
            vo.setOffsetDays(item.getOffsetDays());
            // planDate = orderDate + offsetDays（CPA 实时计算）
            if (order.getOrderDate() != null && item.getOffsetDays() != null) {
                vo.setPlanDate(order.getOrderDate().plusDays(item.getOffsetDays()));
            }
            vo.setActualDate(item.getActualDate());
            vo.setStatus(item.getStatus());
            vo.setRemark(item.getRemark());
            vo.setRedline(item.getRedline());
            list.add(vo);
        }

        String sheetName = order.getContract() + "-明细";
        ExportParams params = new ExportParams(sheetName, "明细", ExcelType.XSSF);
        Workbook workbook = ExcelExportUtil.exportExcel(params, ChecklistExportVO.class, list);
        try {
            workbook.write(os);
        } finally {
            workbook.close();
        }
    }

    /**
     * 从 Excel 导入订单台账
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

        int count = 0;
        for (OrderExcelVo vo : list) {
            if (vo.getContract() == null || vo.getContract().isBlank()) {
                continue; // 跳过空行
            }
            OrderInfo order = new OrderInfo();
            order.setId(UUID.randomUUID().toString().replace("-", "").substring(0, 8));
            order.setContract(vo.getContract());
            order.setPo(vo.getPo());
            order.setCategory(vo.getCategory());
            order.setRegion(vo.getRegion());
            order.setProduct(vo.getProduct());
            order.setQty(vo.getQty());
            order.setFactory(vo.getFactory());
            order.setRep(vo.getRep());
            order.setOrderDate(vo.getOrderDate());
            order.setShipDate(vo.getShipDate());
            order.setCurrentMilestone(vo.getCurrentMilestone() != null ? vo.getCurrentMilestone() : 0);

            orderInfoMapper.insert(order);
            // 自动生成 29 条跟单明细
            checklistItemService.batchCreateItems(order.getId());
            count++;
        }

        log.info("Excel 导入完成: 实际导入 {} 条", count);
        return count;
    }

    /**
     * 判定订单状态（BR-2）
     */
    private String determineStatus(OrderInfo order) {
        // 取 cm 状态
        int cm = order.getCurrentMilestone() != null ? order.getCurrentMilestone() : 0;
        // 计算距下一节点天数
        long days = 0;
        LocalDate nextPlanDate = cpaCalculator.calcNextPlanDate(order.getOrderDate(), cm);
        if (nextPlanDate != null) {
            days = cpaCalculator.calcDaysRemaining(nextPlanDate);
        }
        return cpaCalculator.calcStatus(cm, days);
    }
}
