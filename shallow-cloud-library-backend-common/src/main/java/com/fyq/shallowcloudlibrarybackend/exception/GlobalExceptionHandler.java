package com.fyq.shallowcloudlibrarybackend.exception;

import com.fyq.shallowcloudlibrarybackend.common.BaseResponse;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.common.ResultUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Global exception handler.
 *
 * <p>HTTP status is used for transport semantics, while the response body keeps
 * project-specific business codes.</p>
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<BaseResponse<?>> businessExceptionHandler(BusinessException e) {
        log.error("BusinessException", e);
        BaseResponse<?> body = ResultUtils.error(e.getCode(), e.getMessage());
        return ResponseEntity.status(HttpStatus.valueOf(e.getHttpStatus())).body(body);
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<BaseResponse<?>> runtimeExceptionHandler(RuntimeException e) {
        log.error("RuntimeException", e);
        BaseResponse<?> body = ResultUtils.error(ErrorCode.SYSTEM_ERROR, resolveExceptionMessage(e));
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<BaseResponse<?>> exceptionHandler(Exception e) {
        log.error("Exception", e);
        BaseResponse<?> body = ResultUtils.error(ErrorCode.SYSTEM_ERROR, resolveExceptionMessage(e));
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
    }

    private String resolveExceptionMessage(Throwable throwable) {
        if (throwable instanceof HttpMessageNotReadableException) {
            return "\u8bf7\u6c42\u4f53 JSON \u683c\u5f0f\u9519\u8bef\uff0c\u8bf7\u68c0\u67e5\u5b57\u6bb5\u540d\u548c\u5f15\u53f7\u683c\u5f0f";
        }
        Throwable root = throwable;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        String rootMessage = root.getMessage();
        if (rootMessage != null && !rootMessage.isBlank()) {
            return rootMessage;
        }
        String message = throwable.getMessage();
        if (message != null && !message.isBlank()) {
            return message;
        }
        return "\u670d\u52a1\u5185\u90e8\u5f02\u5e38\uff0c\u8bf7\u67e5\u770b\u540e\u7aef\u65e5\u5fd7\u5b9a\u4f4d\u95ee\u9898";
    }
}
