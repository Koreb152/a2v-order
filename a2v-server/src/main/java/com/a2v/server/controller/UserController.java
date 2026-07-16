package com.a2v.server.controller;

import com.a2v.common.dto.UserDTO;
import com.a2v.server.entity.Result;
import com.a2v.server.entity.User;
import com.a2v.server.service.UserService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/user")
@Tag(name = "用户管理", description = "用户 CRUD")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR')")
    @PostMapping("/add")
    @Operation(summary = "添加用户")
    public Result<Boolean> add(@Validated @RequestBody UserDTO userDTO) {
        log.info("添加用户: username={}, role={}", userDTO.getUsername(), userDTO.getRole());
        userService.addUser(userDTO);
        return Result.success(true);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR')")
    @PostMapping("/update/{id}")
    @Operation(summary = "更新用户")
    public Result<Boolean> update(@PathVariable Long id,
                                  @Validated @RequestBody UserDTO userDTO) {
        log.info("更新用户: id={}", id);
        userService.updateUser(id, userDTO);
        return Result.success(true);
    }

    @PreAuthorize("hasAnyRole('EDITOR','VIEWER','ADMIN')")
    @PostMapping("/list")
    @Operation(summary = "获取用户列表")
    public Result<Page<User>> list(@RequestParam(defaultValue = "1") int page,
                                   @RequestParam(defaultValue = "10") int pageSize) {
        log.info("查询用户列表: page={}, size={}", page, pageSize);
        return Result.success(userService.pageUser(page, pageSize));
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR')")
    @DeleteMapping("/delete/{id}")
    @Operation(summary = "删除用户")
    public Result<Boolean> delete(@PathVariable Long id) {
        log.info("删除用户: id={}", id);
        userService.deleteUser(id);
        return Result.success(true);
    }
}
