package com.etoak.system.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 登录参数
 */
@Data
public class LoginDTO {

    /**
     * 用户名（账号）
     */
    @NotBlank(message = "用户名不能为空")
    private String username;

    /**
     * 密码（明文，由后端进行 BCrypt 散列后比对）
     */
    @NotBlank(message = "密码不能为空")
    private String password;
}
