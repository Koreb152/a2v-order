package com.a2v.common.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 订单台账列表 VO，含 CPA 派生计算字段
 */
@Data
public class OrderListVO {

    private String id;
    private String contract;
    private String po;
    private String category;
    private String region;
    private String product;
    private Integer qty;
    private String factory;
    private String rep;
    private String pm;
    private Long cpaVersionId;
    private String cpaVersionName;
    private LocalDate orderDate;
    private Integer currentMilestone;
    private LocalDate shipDate;
    private String containerNo;
    private String forwarder;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String createdBy;
    private String updatedBy;

    /** CPA 派生：下一节点名称 */
    private String nextMilestone;
    /** CPA 派生：下一节点计划日期 */
    private LocalDate nextPlanDate;
    /** CPA 派生：距下一节点剩余天数 */
    private Long daysRemaining;
    /** CPA 派生：订单状态 */
    private String status;
    /** CPA 派生：完成进度 */
    private BigDecimal progress;
    /** CPA 派生：计划出货日 */
    private LocalDate planShipDate;
}
