package zpr.mrrs.bkd.common;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理，把接口中抛出的异常转成统一返回体
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 处理业务异常
     *
     * @param e 业务异常
     * @return 状态码与异常 code 一致的响应
     */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Result<Void>> handleBusiness(BusinessException e) {
        return ResponseEntity.status(e.getCode()).body(Result.fail(e.getCode(), e.getMessage()));
    }

    /**
     * 处理请求体参数校验失败
     *
     * @param e 参数校验异常
     * @return 400 响应，提示信息取第一条校验失败的消息
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Result<Void>> handleValid(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(DefaultMessageSourceResolvable::getDefaultMessage)
                .orElse("参数校验失败");
        return badRequest(message);
    }

    /**
     * 处理请求体解析失败
     *
     * @param e 消息读取异常
     * @return 400 响应
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Result<Void>> handleNotReadable(HttpMessageNotReadableException e) {
        return badRequest("请求参数格式错误");
    }

    /**
     * 处理未预期的异常，堆栈只记录到后端日志
     *
     * @param e 异常
     * @return 500 响应
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<Void>> handleOther(Exception e) {
        log.error("系统异常", e);
        return ResponseEntity.status(500).body(Result.fail(500, "系统异常，请稍后重试"));
    }

    /**
     * 构造 400 响应
     *
     * @param message 错误提示
     * @return 400 响应
     */
    private ResponseEntity<Result<Void>> badRequest(String message) {
        return ResponseEntity.status(400).body(Result.fail(400, message));
    }
}
