package com.example.farmerfinance.common.exception;

import com.example.farmerfinance.common.result.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * 全局异常处理，保证任何异常都返回 {code, message, data} 结构
 *
 * 约定：
 * 1. 业务异常（BusinessException）的 message 是写给用户看的，原样返回；
 * 2. 其余未预期异常的 message 可能包含 SQL、列名、磁盘路径等内部信息，
 *    一律不返回给前端，只落日志，前端只拿到一句通用提示。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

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

    /**
     * 路径不存在 / 方法不支持：这是请求方的问题，不该报 500。
     * 之前这两个异常会落到下面的兜底分支，前端收到的「服务器开小差」把问题指向了后端。
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public Result<Void> handleNotFound(NoResourceFoundException e) {
        return Result.fail(404, "接口不存在");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public Result<Void> handleMethodNotSupported(HttpRequestMethodNotSupportedException e) {
        return Result.fail(405, "请求方式不支持");
    }

    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e) {
        // 堆栈只进日志：返回给前端的 message 里不能带 SQL 与本地路径
        log.error("未处理异常: {}", e.toString(), e);
        return Result.fail(500, "服务器开小差了，请稍后重试");
    }
}
