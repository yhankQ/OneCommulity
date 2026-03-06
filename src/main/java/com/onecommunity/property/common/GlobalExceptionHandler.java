package com.onecommunity.property.common;

import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BizException.class)
    public ApiResponse<Void> handleBiz(BizException e) {
        // Translate business error code to a user-friendly Chinese message.
        String message = ErrorMessageResolver.resolve(e.getCode(), e.getMessage());
        return ApiResponse.fail(message);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ApiResponse<Void> handleValidation(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
            .findFirst()
            .map(err -> err.getField() + " 参数不合法")
            .orElse("请求参数校验失败");
        return ApiResponse.fail(msg);
    }

    @ExceptionHandler(Exception.class)
    public ApiResponse<Void> handleGeneric(Exception e) {
        return ApiResponse.fail(ErrorMessageResolver.resolve("INTERNAL_ERROR", "系统内部错误，请稍后重试"));
    }
}
