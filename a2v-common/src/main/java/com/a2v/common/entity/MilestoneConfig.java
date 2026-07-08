package com.a2v.common.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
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

    private LocalDateTime updatedAt;
}
