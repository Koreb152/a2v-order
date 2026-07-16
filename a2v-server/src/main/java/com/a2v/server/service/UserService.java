package com.a2v.server.service;

import com.a2v.common.dto.UserDTO;
import com.a2v.server.entity.User;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;

public interface UserService extends IService<User> {
    Boolean addUser(UserDTO userDTO);

    Boolean deleteUser(Long id);

    Boolean updateUser(Long id, UserDTO userDTO);

    //获取分页数据
    Page<User> pageUser(int page, int pageSize);

}
