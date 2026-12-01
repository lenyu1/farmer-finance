package com.example.farmerfinance.common.exception;

import com.example.farmerfinance.common.result.Result;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

/**
 * 全局异常处理，保证任何异常都返回 {code, message, data} 结构
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusiness(BusinessException e) {
        return Result.fail(e.getCode(), e.getMessage());
    }

    /**
     * 文件超过 multipart 上限时，Tomcat 在进入 Controller 之前就拒绝请求，
     * 这里兜一层，避免前端看到「Maximum upload size exceeded」这种看不懂的提示
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Result<Void> handleUploadSize(MaxUploadSizeExceededException e) {
        return Result.fail("文件过大，单个文件请控制在 20MB 以内");
    }

    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e) {
        e.printStackTrace();
        return Result.fail(500, "服务器开小差了：" + e.getMessage());
    }
}
