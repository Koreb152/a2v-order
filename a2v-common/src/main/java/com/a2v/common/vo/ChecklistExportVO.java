package com.a2v.common.vo;

import cn.afterturn.easypoi.excel.annotation.Excel;
import lombok.Data;

import java.time.LocalDate;

/**
 * 跟单明细导出 VO，列与原始 Excel 模板一致
 */
@Data
public class ChecklistExportVO {

    @Excel(name = "序号", width = 6)
    private Integer itemNo;

    @Excel(name = "阶段", width = 10)
    private String stage;

    @Excel(name = "里程碑/事项", width = 25)
    private String milestone;

    @Excel(name = "CPA官方节点", width = 16)
    private String cpaEn;

    @Excel(name = "责任人", width = 10)
    private String owner;

    @Excel(name = "计划日期", width = 14, format = "yyyy-MM-dd")
    private LocalDate planDate;

    @Excel(name = "实际完成", width = 14, format = "yyyy-MM-dd")
    private LocalDate actualDate;

    @Excel(name = "状态", width = 14)
    private String status;

    @Excel(name = "备注", width = 20)
    private String remark;
}
