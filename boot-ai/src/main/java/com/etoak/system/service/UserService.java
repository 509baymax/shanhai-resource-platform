package com.etoak.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.etoak.system.dto.RegisterDTO;
import com.etoak.system.dto.UserDTO;
import com.etoak.system.entity.User;
import com.etoak.system.vo.PageVO;

/**
 * 用户 Service 接口，继承 MyBatis-Plus 通用 IService
 */
public interface UserService extends IService<User> {

    /**
     * 根据用户名查询用户
     */
    User getByUsername(String username);

    /**
     * 校验用户名是否已存在（true=已存在）
     */
    boolean usernameExists(String username);

    /**
     * 分页条件查询用户列表
     *
     * @param page     当前页码
     * @param pageSize 每页条数
     * @param username 用户名（模糊）
     * @param realname 真实姓名（模糊）
     * @param role     角色
     * @param status   状态
     */
    PageVO<User> pageList(Integer page, Integer pageSize,
                          String username, String realname,
                          Integer role, Integer status);

    /**
     * 后台新增用户
     */
    void addUser(UserDTO dto);

    /**
     * 后台编辑用户（密码留空表示不修改）
     */
    void modifyUser(UserDTO dto);

    /**
     * 修改用户状态（0-禁用 1-启用）
     */
    void changeStatus(Integer id, Integer status);

    /**
     * 用户注册
     */
    void register(RegisterDTO dto);

    /**
     * 登录校验，校验通过返回用户信息
     */
    User login(String username, String password);
}
