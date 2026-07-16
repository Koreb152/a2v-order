package com.a2v.server.service.impl;

import com.a2v.server.entity.User;
import com.a2v.server.exception.BusinessException;
import com.a2v.server.mapper.UserMapper;
import com.a2v.server.security.JwtTokenProvider;
import com.a2v.server.service.LoginService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
public class LoginServiceImpl implements LoginService {

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private JwtTokenProvider jwtProvider;

    @Autowired
    private UserMapper userMapper;

    @Override
    public Map<String, Object> login(String username, String password) {
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(username, password)
            );
        } catch (BadCredentialsException e) {
            log.warn("登录失败: username={}", username);
            throw new BusinessException(401, "用户名或密码错误");
        }

        User user = userMapper.selectOne(
            new LambdaQueryWrapper<User>().eq(User::getUsername, username)
        );

        String token = jwtProvider.generateToken(
            (long) user.getId(), user.getUsername(), user.getRole()
        );
        log.info("登录成功: username={}, role={}", username, user.getRole());

        Map<String, Object> userInfo = new HashMap<>();
        userInfo.put("username", user.getUsername());
        userInfo.put("realName", user.getRealName());
        userInfo.put("role", user.getRole());

        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("userInfo", userInfo);
        return result;
    }

    @Override
    public Map<String, Object> refresh(String token) {
        String username = jwtProvider.getUsernameFromToken(token);
        User user = userMapper.selectOne(
            new LambdaQueryWrapper<User>().eq(User::getUsername, username)
        );
        String newToken = jwtProvider.generateToken(
            (long) user.getId(), user.getUsername(), user.getRole()
        );

        Map<String, Object> result = new HashMap<>();
        result.put("token", newToken);
        return result;
    }

    @Override
    public Map<String, Object> me(String username) {
        User user = userMapper.selectOne(
            new LambdaQueryWrapper<User>().eq(User::getUsername, username)
        );
        Map<String, Object> userInfo = new HashMap<>();
        userInfo.put("username", user.getUsername());
        userInfo.put("realName", user.getRealName());
        userInfo.put("role", user.getRole());
        return userInfo;
    }

}
