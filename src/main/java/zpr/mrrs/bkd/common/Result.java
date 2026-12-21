package zpr.mrrs.bkd.common;

import lombok.Data;

/**
 * 统一返回体
 *
 * @param <T> 业务数据类型
 */
@Data
public class Result<T> {

    /**
     * 状态码，0 表示成功，失败时与 HTTP 状态码一致
     */
    private int code;

    /**
     * 提示信息，成功时为 ok
     */
    private String message;

    /**
     * 业务数据，失败时为 null
     */
    private T data;

    /**
     * 构造携带数据的成功响应
     *
     * @param data 业务数据
     * @param <T> 业务数据类型
     * @return 成功响应
     */
    public static <T> Result<T> ok(T data) {
        Result<T> result = new Result<>();
        result.code = 0;
        result.message = "ok";
        result.data = data;
        return result;
    }

    /**
     * 构造不携带数据的成功响应
     *
     * @param <T> 业务数据类型
     * @return 成功响应
     */
    public static <T> Result<T> ok() {
        return ok(null);
    }

    /**
     * 构造失败响应
     *
     * @param code 错误码，与 HTTP 状态码一致
     * @param message 错误提示
     * @param <T> 业务数据类型
     * @return 失败响应
     */
    public static <T> Result<T> fail(int code, String message) {
        Result<T> result = new Result<>();
        result.code = code;
        result.message = message;
        return result;
    }
}
