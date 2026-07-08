package com.a2v.common.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDate;
import java.time.LocalDateTime;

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

    private String remark;

    private LocalDateTime updatedAt;
}
