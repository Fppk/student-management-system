package edu.student.common;

/**
 * 统一响应包装（第 4 章）。所有 REST 接口必须返回本类型。
 * 公共契约：改动会影响所有接口的返回格式，请走 PR 并说明原因。
 */
public record Result<T>(int code, String message, T data) {

    public static <T> Result<T> ok(T data) {
        return new Result<>(200, "success", data);
    }

    public static <T> Result<T> ok() {
        return new Result<>(200, "success", null);
    }

    public static <T> Result<T> fail(int code, String message) {
        return new Result<>(code, message, null);
    }
}