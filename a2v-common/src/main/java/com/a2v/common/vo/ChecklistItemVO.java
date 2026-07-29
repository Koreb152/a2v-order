package com.a2v.common.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 跟单明细 VO，合并 checklist_item 实际数据 + checklist_template 模板字段
 */
@Data
public class ChecklistItemVO {

    /** 明细 ID */
    private Long id;
    /** 订单 ID */
    private String orderId;
    /** 明细序号 1~29 */
    private Integer itemNo;
    /** 状态：NOT_STARTED / IN_PROGRESS / COMPLETED / DELAYED / NOT_APPLICABLE */
    private String status;
    /** 实际完成日期 */
    private LocalDate actualDate;
    /** 备注 */
    private String remark;
    /** 计划日期 = orderDate + template.offsetDays */
    private LocalDate planDate;
    /** 明细更新时间 */
    private LocalDateTime updatedAt;

    /** 模板：阶段名 */
    private String stage;
    /** 模板：阶段排序 */
    private Integer stageOrder;
    /** 模板：阶段色值 */
    private String stageColor;
    /** 模板：里程碑/事项描述 */
    private String milestone;
    /** 模板：CPA 官方英文节点名 */
    private String cpaEn;
    /** 模板：责任人 */
    private String owner;
    /** 模板：偏移天数 */
    private Integer offsetDays;
    /** 模板：关联关键里程碑索引 */
    private Integer keyMilestone;
    /** 模板：美国专属 */
    private Integer usOnly;
    /** 模板：红线说明 */
    private String redline;
}
