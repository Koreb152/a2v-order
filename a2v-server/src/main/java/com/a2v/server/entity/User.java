package com.a2v.server.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

@Data
@Accessors(chain = true)
@TableName("user")
public class User {
    //设置主键自增
    @TableId(value = "id",type = IdType.AUTO)
    private Integer id;

    private String username;
    private String password;
    private String realName;
    private String role;
    private Boolean enabled;
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(value = "updated_at", fill = FieldFill.UPDATE)
    private LocalDateTime updateTime;

}
