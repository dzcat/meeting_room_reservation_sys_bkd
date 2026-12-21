package zpr.mrrs.bkd.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import zpr.mrrs.bkd.entity.User;

import java.util.Optional;

/**
 * 用户数据访问接口
 */
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * 判断用户名是否已存在
     *
     * @param username 登录名
     * @return 已存在返回 true，否则返回 false
     */
    boolean existsByUsername(String username);

    /**
     * 按用户名查询用户
     *
     * @param username 登录名
     * @return 用户，可能为空
     */
    Optional<User> findByUsername(String username);
}
