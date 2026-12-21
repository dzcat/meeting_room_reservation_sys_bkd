package zpr.mrrs.bkd.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import zpr.mrrs.bkd.entity.UserSession;

/**
 * 登录会话数据访问接口
 */
public interface UserSessionRepository extends JpaRepository<UserSession, Long> {

    /**
     * 按令牌删除会话
     *
     * @param token 会话令牌
     */
    void deleteByToken(String token);
}
