package zpr.mrrs.bkd.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 注册请求参数
 */
@Data
public class RegisterRequest {

    /**
     * 登录名，必填，3 到 20 位，全库唯一
     */
    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 20, message = "用户名长度需为3到20位")
    private String username;

    /**
     * 密码，必填，6 到 32 位，后端加密后入库
     */
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 32, message = "密码长度需为6到32位")
    private String password;

    /**
     * 真实姓名，必填，不超过 50 位
     */
    @NotBlank(message = "真实姓名不能为空")
    @Size(max = 50, message = "真实姓名不能超过50位")
    private String realName;

    /**
     * 手机号，选填，不超过 20 位，暂不做格式校验
     */
    @Size(max = 20, message = "手机号不能超过20位")
    private String phone;

    /**
     * 邮箱，选填，不超过 100 位，暂不做格式校验
     */
    @Size(max = 100, message = "邮箱不能超过100位")
    private String email;
}
