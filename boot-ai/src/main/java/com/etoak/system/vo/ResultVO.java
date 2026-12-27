package com.etoak.system.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ResultVO<T> {

    /**
     * 响应码
     */
    private Integer code;

    /**
     * 响应消息
     */
    private String message;

    /**
     * 响应结果
     */
    private T data;

    /**
     * 默认执行成功后的响应码
     */
    public static final int SUCCESS_CODE = 200;

    /**
     * 默认执行成功后的响应消息
     */
    public static final String SUCCESS_MESSAGE = "success";

    /**
     * 默认执行失败后的响应码
     */
    public static final int FAILED_CODE = 500;

    /**
     * 默认执行失败后的响应消息
     */
    public static final String FAILED_MESSAGE = "系统异常！";

    /**
     * 添加、更新、删除接口调用
     */
    public static <T> ResultVO<T> success() {
        return success(null);
    }

    /**
     * 查询接口执行后调用
     */
    public static <T> ResultVO<T> success(T data) {
        return new ResultVO<>(SUCCESS_CODE, SUCCESS_MESSAGE, data);
    }

    public static <T> ResultVO<T> failed(String message) {
        return failed(FAILED_CODE, message);
    }

    public static <T> ResultVO<T> failed(int code, String message) {
        return new ResultVO<>(code, message, null);
    }

    public static <T> ResultVO<T> failed() {
        return failed(FAILED_MESSAGE);
    }
}
