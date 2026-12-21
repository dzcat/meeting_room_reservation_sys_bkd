package zpr.mrrs.bkd.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import zpr.mrrs.bkd.entity.User;

import java.time.LocalDateTime;

/**
 * 返回给前端的用户信息，不含密码
 */
@Data
public class UserVO {

    /**
     * 主键
     */
    private Long id;

    /**
     * 登录名
     */
    private String username;

    /**
     * 真实姓名
     */
    private String realName;

    /**
     * 手机号
     */
    private String phone;

    /**
     * 邮箱
     */
    private String email;

    /**
     * 角色，0 普通用户，1 管理员
     */
    private Integer role;

    /**
     * 账号状态，0 禁用，1 可用
     */
    private Integer status;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;

    /**
     * 由用户实体转换成返回对象，不复制密码
     *
     * @param user 用户实体
     * @return 用户信息对象
     */
    public static UserVO from(User user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setPhone(user.getPhone());
        vo.setEmail(user.getEmail());
        vo.setRole(user.getRole());
        vo.setStatus(user.getStatus());
        vo.setCreateTime(user.getCreateTime());
        vo.setUpdateTime(user.getUpdateTime());
        return vo;
    }
}
