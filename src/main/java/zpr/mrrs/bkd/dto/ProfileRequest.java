package zpr.mrrs.bkd.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改个人资料请求参数
 */
@Data
public class ProfileRequest {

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
