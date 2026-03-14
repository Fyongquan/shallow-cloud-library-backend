package com.fyq.shallowcloudlibrarybackend.exception;


import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;

/**
 * 自定义异常类
 *
 * @author <a href="https://github.com/Fyongquan">FuYongquan</a>
 * @version 1.0.0
 * @date 2025/9/28
 */
public class BusinessException extends RuntimeException {

    /**
     * 错误码
     */
    private final int code;

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.code = errorCode.getCode();
    }

    public BusinessException(ErrorCode errorCode, String message) {
        super(message);
        this.code = errorCode.getCode();
    }

    public int getCode() {
        return code;
    }
}
