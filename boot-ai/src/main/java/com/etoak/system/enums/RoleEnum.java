package com.etoak.system.enums;

import lombok.Getter;

/**
 * 角色枚举：维护 role 数字值与角色名称的映射关系
 * 1-管理员 2-供应方 3-需求方
 */
@Getter
public enum RoleEnum {

    ADMIN(1, "管理员"),
    MERCHANT(2, "供应方"),
    USER(3, "需求方");

    /**
     * 角色数字值（存入数据库）
     */
    private final Integer code;

    /**
     * 角色名称（返回前端展示）
     */
    private final String name;

    RoleEnum(Integer code, String name) {
        this.code = code;
        this.name = name;
    }

    /**
     * 根据角色数字值获取角色名称
     */
    public static String getName(Integer code) {
        if (code == null) {
            return "";
        }
        for (RoleEnum role : values()) {
            if (role.code.equals(code)) {
                return role.name;
            }
        }
        return "未知角色";
    }

    /**
     * 校验角色数字值是否合法
     */
    public static boolean isValid(Integer code) {
        if (code == null) {
            return false;
        }
        for (RoleEnum role : values()) {
            if (role.code.equals(code)) {
                return true;
            }
        }
        return false;
    }
}
