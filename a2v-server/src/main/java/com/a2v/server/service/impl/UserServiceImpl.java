package com.a2v.server.service.impl;

import com.a2v.common.dto.UserDTO;
import com.a2v.server.entity.User;
import com.a2v.server.exception.BusinessException;
import com.a2v.server.mapper.UserMapper;
import com.a2v.server.service.UserService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {
    @Autowired
    private UserMapper userMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean addUser(UserDTO userDTO) {
        Long count = userMapper.selectCount(
            new LambdaQueryWrapper<User>().eq(User::getUsername, userDTO.getUsername())
        );
        if (count > 0) {
            throw new BusinessException(400, "用户已存在");
        }
        User user = new User();
        user.setUsername(userDTO.getUsername());
        user.setPassword(passwordEncoder.encode(userDTO.getPassword()));
        user.setRealName(userDTO.getRealName());
        user.setRole(userDTO.getRole());
        user.setEnabled(userDTO.getEnabled() == null || userDTO.getEnabled() == 1);
        if (userMapper.insert(user) <= 0) {
            throw new BusinessException(500, "添加用户失败");
        }
        log.info("用户创建成功: username={}, role={}", user.getUsername(), user.getRole());
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteUser(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if ("ADMIN".equals(user.getRole())) {
            throw new BusinessException(403, "不能删除管理员用户");
        }
        if (userMapper.deleteById(id) <= 0) {
            throw new BusinessException(500, "删除用户失败");
        }
        log.info("用户删除成功: id={}, username={}", id, user.getUsername());
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateUser(Long id, UserDTO userDTO) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (userDTO.getUsername() != null && !userDTO.getUsername().equals(user.getUsername())) {
            Long count = userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getUsername, userDTO.getUsername())
            );
            if (count > 0) {
                throw new BusinessException(400, "用户名已存在");
            }
            user.setUsername(userDTO.getUsername());
        }
        if (userDTO.getRealName() != null) {
            user.setRealName(userDTO.getRealName());
        }
        if (userDTO.getPassword() != null && !userDTO.getPassword().isEmpty()) {
            user.setPassword(passwordEncoder.encode(userDTO.getPassword()));
        }
        if (userDTO.getRole() != null) {
            user.setRole(userDTO.getRole());
        }
        if (userDTO.getEnabled() != null) {
            user.setEnabled(userDTO.getEnabled() == 1);
        }
        if (userMapper.updateById(user) <= 0) {
            throw new BusinessException(500, "更新用户失败");
        }
        log.info("用户更新成功: id={}", id);
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Page<User> pageUser(int page, int pageSize) {
        Page<User> pageObj = new Page<>(page, pageSize);
        return userMapper.selectPage(pageObj, null);

    }
}
