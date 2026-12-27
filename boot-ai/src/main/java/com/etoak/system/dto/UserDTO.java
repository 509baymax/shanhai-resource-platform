package com.etoak.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 后台管理-新增/编辑用户参数
 */
@Data
public class UserDTO {

    /**
     * 主键：编辑时必传，新增时不传
     */
    private Integer id;

    /**
     * 用户名（账号）
     */
    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 20, message = "用户名长度需为3-20位")
    private String username;

    /**
     * 密码：新增时必填，编辑时留空表示不修改密码
     */
    @Size(max = 20, message = "密码长度不能超过20位")
    private String password;

    /**
     * 角色：1-管理员 2-供应方 3-需求方
     */
    @NotNull(message = "请选择角色")
    private Integer role;

    /**
     * 真实姓名（昵称）
     */
    @NotBlank(message = "真实姓名不能为空")
    @Size(max = 20, message = "真实姓名长度不能超过20位")
    private String realname;

    /**
     * 状态：0-禁用 1-启用
     */
    private Integer status;
}
