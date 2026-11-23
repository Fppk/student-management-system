package edu.student.common;

/**
 * 业务异常。业务代码抛这个即可，由 {@link GlobalExceptionHandler} 统一转成 Result。
 * 默认 HTTP 400。
 */
public class BizException extends RuntimeException {

    private final int code;

    public BizException(String message) {
        this(400, message);
    }

    public BizException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() {
        return code;
    }

    public int getHttpStatus() {
        return code == 0 ? 400 : code;
    }
}