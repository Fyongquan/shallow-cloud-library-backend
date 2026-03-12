package com.fyq.shallowcloudlibrarybackend.common;

/**
 * Unified business error codes.
 *
 * <p>HTTP status describes transport and auth semantics, while business code
 * keeps stable application meaning for frontend and observability.</p>
 */
public enum ErrorCode {

    SUCCESS(200, 200, "ok"),
    PARAMS_ERROR(40000, 400, "请求参数错误"),
    NOT_LOGIN_ERROR(40100, 401, "未登录"),
    NO_AUTH_ERROR(40101, 403, "无权限"),
    NOT_FOUND_ERROR(40400, 404, "请求数据不存在"),
    FORBIDDEN_ERROR(40300, 403, "禁止访问"),
    SYSTEM_ERROR(50000, 500, "系统内部异常"),
    OPERATION_ERROR(50001, 500, "操作失败");

    /**
     * Business code carried in BaseResponse.
     */
    private final int code;

    /**
     * HTTP status returned by controller or gateway.
     */
    private final int httpStatus;

    /**
     * Human readable message.
     */
    private final String message;

    ErrorCode(int code, int httpStatus, String message) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.message = message;
    }

    public int getCode() {
        return code;
    }

    public int getHttpStatus() {
        return httpStatus;
    }

    public String getMessage() {
        return message;
    }
}