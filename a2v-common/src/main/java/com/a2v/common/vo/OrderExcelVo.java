package com.a2v.common.vo;

import cn.afterturn.easypoi.excel.annotation.Excel;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 订单台账导出/导入 VO，列结构与原 Excel 完全对齐
 */
@Data
public class OrderExcelVo {

    @Excel(name = "序号", width = 6)
    private Integer index;

    @Excel(name = "我方合同号", width = 20)
    private String contract;

    @Excel(name = "A2V PO", width = 14)
    private String po;

    @Excel(name = "品类", width = 8)
    private String category;

    @Excel(name = "出口地区", width = 10)
    private String region;

    @Excel(name = "工厂", width = 14)
    private String factory;

    @Excel(name = "业务员", width = 8)
    private String rep;

    @Excel(name = "数量", width = 8)
    private Integer qty;

    @Excel(name = "下单日", width = 12, format = "yyyy-MM-dd")
    private LocalDate orderDate;

    // ---- CPA 派生字段 ----

    @Excel(name = "当前进展", width = 16)
    private String currentMilestoneName;

    @Excel(name = "完成进度", width = 10)
    private BigDecimal progress;

    @Excel(name = "下一关键节点", width = 16)
    private String nextMilestone;

    @Excel(name = "下一节点计划日", width = 16, format = "yyyy-MM-dd")
    private LocalDate nextPlanDate;

    @Excel(name = "距今(天)", width = 10)
    private Long daysRemaining;

    @Excel(name = "状态", width = 10)
    private String status;

    @Excel(name = "计划出货日", width = 14, format = "yyyy-MM-dd")
    private LocalDate planShipDate;

    // ---- 实体补充字段 ----

    @Excel(name = "船期", width = 12, format = "yyyy-MM-dd")
    private LocalDate shipDate;

    @Excel(name = "柜号", width = 16)
    private String containerNo;

    @Excel(name = "货代", width = 14)
    private String forwarder;

    @Excel(name = "备注", width = 20)
    private String remark;
}
