package com.a2v.server.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Accessors(chain = true)
@TableName("order_info")
public class OrderInfo {

    @TableId(value = "id")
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

    private LocalDate orderDate;

    private Integer currentMilestone;

    private LocalDate shipDate;

    private String containerNo;

    private String forwarder;

    private String remark;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
    @TableField(fill= FieldFill.INSERT)
    private String createdBy;
    @TableField(fill=FieldFill.UPDATE)
    private String updatedBy;
}
