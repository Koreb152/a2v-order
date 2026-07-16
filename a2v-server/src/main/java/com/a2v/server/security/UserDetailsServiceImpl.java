package com.a2v.server.security;

import com.a2v.server.entity.User;
import com.a2v.server.mapper.UserMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 代替SS去数据库查询用户信息
 * 因为SS不认识项目的数据库，只认识一个叫做UserDetailsService的接口,所以我们必须实现这个接口
 * 不实现这个接口无法知道要管理的user对象
 * 这里面只需要实现
 */
@Service
public class UserDetailsServiceImpl implements UserDetailsService {
    @Autowired
    private UserMapper userMapper;

    /**
     * 查询需要被SS管理的用户，放入到SS的容器内
     *
     * @param username the username identifying the user whose data is required.
     * @return 将user转为Spring Security认识的对象
     * @throws UsernameNotFoundException 用户名未找到
     */
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // 1.从数据库中查询用户
        User user = userMapper.selectOne(
            new LambdaQueryWrapper<User>().eq(User::getUsername, username)
        );

        // 2.用户不存在
        if (user == null) {
            throw new UsernameNotFoundException(username + "不存在");
        }

        // 3.账号被禁用
        if (!user.getEnabled()) {
            throw new DisabledException("账号已经被禁用");
        }

        // 4.返回用户，转为SS认识的对象
        return new org.springframework.security.core.userdetails.User(
            user.getUsername(), //用户名
            user.getPassword(), //已经被BCrypt加密后的密码
            user.getEnabled(), //是否启用
            true, true, true,
            List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole())) //权限
        );
    }
}
