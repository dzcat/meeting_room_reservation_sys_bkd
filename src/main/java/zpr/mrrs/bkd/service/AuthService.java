package zpr.mrrs.bkd.service;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import zpr.mrrs.bkd.common.BusinessException;
import zpr.mrrs.bkd.dto.RegisterRequest;
import zpr.mrrs.bkd.entity.User;
import zpr.mrrs.bkd.repository.UserRepository;

import java.time.LocalDateTime;

/**
 * 认证相关业务
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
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
            // 数据库唯一索引，防止并发注册时出现重复用户名
            userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(409, "用户名已存在");
        }
    }
}
