package com.a2v.common.vo;

import cn.afterturn.easypoi.excel.annotation.Excel;
import lombok.Data;

import java.time.LocalDate;

/**
 * 跟单明细导出 VO
 */
@Data
public class ChecklistExportVO {

    @Excel(name = "序号", width = 6)
    private Integer itemNo;

    @Excel(name = "阶段", width = 10)
    private String stage;

    @Excel(name = "里程碑/事项", width = 25)
    private String milestone;

    @Excel(name = "责任人", width = 10)
    private String owner;

    @Excel(name = "偏移天数", width = 8)
    private Integer offsetDays;

    @Excel(name = "计划日期", width = 14, format = "yyyy-MM-dd")
    private LocalDate planDate;

    @Excel(name = "实际日期", width = 14, format = "yyyy-MM-dd")
    private LocalDate actualDate;

    @Excel(name = "状态", width = 14)
    private String status;

    @Excel(name = "备注", width = 20)
    private String remark;

    @Excel(name = "红线说明", width = 20)
    private String redline;
}
