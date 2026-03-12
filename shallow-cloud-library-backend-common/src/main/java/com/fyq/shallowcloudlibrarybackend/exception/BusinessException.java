package com.fyq.shallowcloudlibrarybackend.exception;

import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;

/**
 * Custom business exception.
 */
public class BusinessException extends RuntimeException {

    /**
     * Stable business code returned in the response body.
     */
    private final int code;

    /**
     * HTTP status returned to the client.
     */
    private final int httpStatus;

    public BusinessException(int code, int httpStatus, String message) {
        super(message);
        this.code = code;
        this.httpStatus = httpStatus;
    }

    public BusinessException(int code, String message) {
        this(code, 500, message);
    }

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.code = errorCode.getCode();
        this.httpStatus = errorCode.getHttpStatus();
    }

    public BusinessException(ErrorCode errorCode, String message) {
        super(message);
        this.code = errorCode.getCode();
        this.httpStatus = errorCode.getHttpStatus();
    }

    public int getCode() {
        return code;
    }

    public int getHttpStatus() {
        return httpStatus;
    }
}