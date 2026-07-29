package com.a2v.server.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

@Data
@Accessors(chain = true)
@TableName("cpa_milestone")
public class CpaMilestone {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long versionId;

    private Integer idx;

    private String name;

    private Integer offsetDays;

    private String cpaEn;

    private LocalDateTime updatedAt;
}
