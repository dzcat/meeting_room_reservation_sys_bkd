package zpr.mrrs.bkd.service;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import zpr.mrrs.bkd.common.BusinessException;
import zpr.mrrs.bkd.dto.LoginRequest;
import zpr.mrrs.bkd.dto.ProfileRequest;
import zpr.mrrs.bkd.dto.RegisterRequest;
import zpr.mrrs.bkd.dto.UserVO;
import zpr.mrrs.bkd.entity.User;
import zpr.mrrs.bkd.entity.UserSession;
import zpr.mrrs.bkd.repository.UserRepository;
import zpr.mrrs.bkd.repository.UserSessionRepository;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 认证相关业务
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    /**
     * 会话有效期，单位小时
     */
    public static final int SESSION_HOURS = 8;

    private final UserRepository userRepository;
    private final UserSessionRepository userSessionRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * 注册普通员工账号
     * 只产生 role 为 0 的用户，管理员由人工添加
     *
     * @param request 注册请求参数
     * @throws BusinessException 用户名已存在时抛出 409 业务异常
     */
    @Transactional
    public void register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new BusinessException(409, "用户名已存在");
        }
        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRealName(request.getRealName());
        user.setPhone(request.getPhone());
        user.setEmail(request.getEmail());
        // 注册只产生普通员工，管理员由人工添加
        user.setRole(0);
        user.setStatus(1);
        LocalDateTime now = LocalDateTime.now();
        user.setCreateTime(now);
        user.setUpdateTime(now);
        try {
            // 数据库唯一索引兜底，并发注册同名时在这里拦住
            userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(409, "用户名已存在");
        }
    }

    /**
     * 登录
     * 查用户名、校验密码、写入会话
     *
     * @param request 登录请求参数
     * @return 会话令牌与用户信息
     * @throws BusinessException 用户名或密码错误时抛出 401，账号禁用时抛出 403
     */
    @Transactional
    public LoginResult login(LoginRequest request) {
        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new BusinessException(401, "用户名或密码错误"));
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(401, "用户名或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(403, "账号已禁用");
        }
        LocalDateTime now = LocalDateTime.now();
        String token = UUID.randomUUID().toString().replace("-", "");
        UserSession session = new UserSession();
        session.setToken(token);
        session.setUserId(user.getId());
        session.setCreateTime(now);
        session.setExpireTime(now.plusHours(SESSION_HOURS));
        userSessionRepository.save(session);
        return new LoginResult(token, UserVO.from(user));
    }

    /**
     * 退出登录，删除当前令牌对应的会话
     *
     * @param token 会话令牌，可能为空
     */
    @Transactional
    public void logout(String token) {
        if (token != null) {
            userSessionRepository.deleteByToken(token);
        }
    }

    /**
     * 根据令牌获取当前登录用户
     * 校验会话是否存在、是否过期以及账号是否可用
     *
     * @param token 会话令牌，可能为空
     * @return 当前登录用户
     * @throws BusinessException 未登录、会话过期或账号不可用时抛出 401 业务异常
     */
    public User me(String token) {
        if (token == null) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        UserSession session = userSessionRepository.findByToken(token)
                .orElseThrow(() -> new BusinessException(401, "未登录或登录已过期"));
        if (session.getExpireTime().isBefore(LocalDateTime.now())) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        User user = userRepository.findById(session.getUserId())
                .orElseThrow(() -> new BusinessException(401, "未登录或登录已过期"));
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(401, "账号不可用");
        }
        return user;
    }

    /**
     * 修改个人资料
     * 只修改真实姓名、手机号和邮箱，用户名与角色不可修改
     *
     * @param userId 当前登录用户 id
     * @param request 修改资料请求参数
     * @return 更新后的用户信息
     * @throws BusinessException 用户不存在时抛出 404 业务异常
     */
    @Transactional
    public UserVO profile(Long userId, ProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(404, "用户不存在"));
        user.setRealName(request.getRealName());
        user.setPhone(request.getPhone());
        user.setEmail(request.getEmail());
        user.setUpdateTime(LocalDateTime.now());
        return UserVO.from(userRepository.save(user));
    }

    /**
     * 登录结果，token 用于写 Cookie
     *
     * @param token 会话令牌
     * @param user 用户信息
     */
    public record LoginResult(String token, UserVO user) {
    }
}
