package com.a2v.common.vo;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 订单分页响应 VO，含各状态统计
 */
@Data
public class OrderPageVO {

    /** 状态统计：total/running/urgent/delayed/completed/notStarted */
    private Map<String, Long> stats;
    /** 订单列表（含 CPA 派生字段） */
    private List<OrderListVO> list;
    /** 总记录数 */
    private Long total;
    /** 当前页码 */
    private Long page;
    /** 每页条数 */
    private Long size;
}
