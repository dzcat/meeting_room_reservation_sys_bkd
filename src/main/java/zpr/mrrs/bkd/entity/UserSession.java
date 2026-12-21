package zpr.mrrs.bkd.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 登录会话实体，对应 user_session 表
 */
@Entity
@Table(name = "user_session")
@Getter
@Setter
public class UserSession {

    /**
     * 主键，自增
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 会话令牌
     */
    private String token;

    /**
     * 所属用户 id
     */
    @Column(name = "user_id")
    private Long userId;

    /**
     * 创建时间，即登录时间
     */
    @Column(name = "create_time")
    private LocalDateTime createTime;

    /**
     * 过期时间
     */
    @Column(name = "expire_time")
    private LocalDateTime expireTime;
}
