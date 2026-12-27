package com.etoak.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

/**
 * 用户实体类，对应数据库 user 表
 * 表字段：id、username、password、role、realname、status
 */
@Data
@TableName("user")
public class User {

    /**
     * 主键，自增
     */
    @TableId(type = IdType.AUTO)
    private Integer id;

    /**
     * 用户名（账号）
     */
    private String username;

    /**
     * 密码（BCrypt 散列后存储，响应时不返回）
     */
    @JsonIgnore
    private String password;

    /**
     * 角色：1-管理员 2-供应方 3-需求方
     */
    private Integer role;

    /**
     * 真实姓名（昵称）
     */
    private String realname;

    /**
     * 状态：0-禁用 1-启用
     */
    private Integer status;

    /**
     * 角色名称（非数据库字段，由 role 枚举映射得到后返回给前端）
     */
    @TableField(exist = false)
    private String roleName;
}
