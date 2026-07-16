package com.a2v.common.vo;

import cn.afterturn.easypoi.excel.annotation.Excel;
import lombok.Data;

import java.time.LocalDate;

/**
 * 订单导出Excel
 */
@Data
public class OrderExcelVo {
    @Excel(name = "序号", width = 6)
    private Integer index;

    @Excel(name = "合同号", width = 20)
    private String contract;

    @Excel(name = "PO", width = 20)
    private String po;

    @Excel(name = "品类", width = 12)
    private String category;

    @Excel(name = "地区", width = 10)
    private String region;

    @Excel(name = "产品", width = 15)
    private String product;

    @Excel(name = "数量", width = 8)
    private Integer qty;

    @Excel(name = "工厂", width = 12)
    private String factory;

    @Excel(name = "业务员", width = 10)
    private String rep;

    @Excel(name = "下单日", width = 14, format = "yyyy-MM-dd")
    private LocalDate orderDate;

    @Excel(name = "出货日", width = 14, format = "yyyy-MM-dd")
    private LocalDate shipDate;

    @Excel(name = "当前里程碑", width = 14)
    private Integer currentMilestone;

    @Excel(name = "订单状态", width = 12)
    private String status;
}
