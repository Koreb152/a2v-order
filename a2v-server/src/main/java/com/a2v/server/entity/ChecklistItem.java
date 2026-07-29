package com.a2v.server.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 跟单明细
 */
@Data
@Accessors(chain = true)
@TableName("checklist_item")
public class ChecklistItem {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private String orderId;

    private Integer itemNo;

    private String status;

    private LocalDate actualDate;

    private LocalDate planDate;

    private String remark;
    @TableField(fill = FieldFill.UPDATE)
    private LocalDateTime updatedAt;
}
