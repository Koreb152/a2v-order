package com.a2v.server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
@TableName("checklist_template")
public class ChecklistTemplate {

    @TableId(value = "item_no", type = IdType.INPUT)
    private Integer itemNo;

    private String stage;

    private Integer stageOrder;

    private String stageColor;

    private String milestone;

    private String cpaEn;

    private String owner;

    private Integer offsetDays;

    private Integer keyMilestone;

    private Integer usOnly;

    private String redline;
}
