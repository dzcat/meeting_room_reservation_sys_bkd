package zpr.mrrs.bkd.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 登录请求参数
 */
@Data
public class LoginRequest {

    /**
     * 登录名，必填
     */
    @NotBlank(message = "用户名不能为空")
    private String username;

    /**
     * 密码，必填
     */
    @NotBlank(message = "密码不能为空")
    private String password;
}
