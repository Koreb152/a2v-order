package com.a2v.server.config;

import com.a2v.server.entity.User;
import com.a2v.server.mapper.UserMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 每次启动时作为检查对当前数据库内是否存在默认账号admin,如果不存在则创建
 * 默认账号:amdin/admin
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        User admin = userMapper.selectOne(
            new LambdaQueryWrapper<User>().eq(User::getUsername, "admin"));
        if (admin == null) {
            admin = new User();
            admin.setUsername("admin");
            admin.setPassword(passwordEncoder.encode("admin"));
            admin.setRealName("管理员");
            admin.setRole("ADMIN");
            admin.setEnabled(true);
            userMapper.insert(admin);
            log.info("默认 admin 用户创建成功");
        } else if (!admin.getPassword().startsWith("$2a$")) {
            admin.setPassword(passwordEncoder.encode("admin"));
            userMapper.updateById(admin);
            log.info("admin 密码已更新为 BCrypt 加密");
        } else {
            log.info("默认 admin 用户已存在，跳过");
        }
    }
}
