package zpr.mrrs.bkd.common;

import lombok.Getter;

/**
 * 业务异常，由全局异常处理器转成统一返回体
 */
@Getter
public class BusinessException extends RuntimeException {

    /**
     * 错误码，作为 HTTP 状态码返回
     */
    private final int code;

    /**
     * 创建业务异常
     *
     * @param code 错误码，与 HTTP 状态码一致
     * @param message 错误提示
     */
    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }
}
