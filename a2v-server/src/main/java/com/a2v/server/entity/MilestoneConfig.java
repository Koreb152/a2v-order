package com.a2v.server.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

@Data
@Accessors(chain = true)
@TableName("milestone_config")
public class MilestoneConfig {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Integer idx;

    private String name;

    private Integer offsetDays;

    private String cpaEn;

    @TableField(fill= FieldFill.UPDATE)
    private LocalDateTime updatedAt;
}
