package com.etoak.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 用户注册参数
 */
@Data
public class RegisterDTO {

    /**
     * 用户名（账号）
     */
    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 20, message = "用户名长度需为3-20位")
    private String username;

    /**
     * 密码（明文，由后端进行 BCrypt 散列）
     */
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 20, message = "密码长度需为6-20位")
    private String password;

    /**
     * 确认密码
     */
    @NotBlank(message = "确认密码不能为空")
    private String confirmPassword;

    /**
     * 角色：注册时只能选择 2-供应方 / 3-需求方
     */
    @NotNull(message = "请选择角色")
    private Integer role;

    /**
     * 真实姓名（昵称）
     */
    @NotBlank(message = "真实姓名不能为空")
    @Size(max = 20, message = "真实姓名长度不能超过20位")
    private String realname;
}
