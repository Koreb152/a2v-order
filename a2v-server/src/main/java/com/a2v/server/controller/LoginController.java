package com.a2v.server.controller;

import com.a2v.common.dto.LoginDTO;
import com.a2v.server.entity.Result;
import com.a2v.server.service.LoginService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/auth")
@Tag(name = "登录接口", description = "登录相关接口")
public class LoginController {

    @Autowired
    private LoginService loginService;

    /**
     * 登录
     *
     * @param loginDTO 用户名和密码
     * @return token + userInfo
     */
    @Operation(summary = "登录")
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@Validated @RequestBody LoginDTO loginDTO) {
        log.info("用户登录: {}", loginDTO.getUsername());
        Map<String, Object> data = loginService.login(
            loginDTO.getUsername(), loginDTO.getPassword()
        );
        return Result.success(data);
    }

    /**
     * 刷新 Token
     *
     * @param request HTTP 请求
     * @return 新 token
     */
    @Operation(summary = "刷新Token")
    @PostMapping("/refresh")
    public Result<Map<String, Object>> refresh(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (bearerToken == null || !bearerToken.startsWith("Bearer ")) {
            log.warn("Token 刷新失败：未提供有效 Token");
            return Result.error(401, "未提供有效的 Token");
        }
        String token = bearerToken.substring(7);
        Map<String, Object> data = loginService.refresh(token);
        log.info("Token 刷新成功");
        return Result.success(data);
    }

    /**
     * 获取当前登录用户信息
     *
     * @return userInfo
     */
    @Operation(summary = "获取登录用户信息")
    @GetMapping("/me")
    public Result<Map<String, Object>> me() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        log.info("查询当前用户信息: {}", username);
        Map<String, Object> data = loginService.me(username);
        return Result.success(data);
    }
    
}
