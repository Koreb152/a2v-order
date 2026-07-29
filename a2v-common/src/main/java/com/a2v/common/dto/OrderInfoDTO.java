package com.a2v.common.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

/**
 * 订单信息 DTO
 */
@Data
public class OrderInfoDTO {

    @NotBlank(message = "合同号不能为空")
    private String contract;

    private String po;

    @NotBlank(message = "品类不能为空")
    private String category;

    @NotBlank(message = "地区不能为空")
    private String region;

    private String product;

    private Integer qty;

    private String factory;

    private String rep;

    private String pm;

    private Long cpaVersionId;

    @NotNull(message = "下单日不能为空")
    private LocalDate orderDate;

    private Integer currentMilestone;

    private LocalDate shipDate;

    private String containerNo;

    private String forwarder;

    private String remark;
}
