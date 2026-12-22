package zpr.mrrs.bkd.config;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import zpr.mrrs.bkd.common.BusinessException;
import zpr.mrrs.bkd.entity.User;
import zpr.mrrs.bkd.service.AuthService;

/**
 * 登录拦截器
 * 从 Cookie 取令牌，交给 AuthService 校验，把当前用户放入请求属性
 */
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    /**
     * 当前用户属性名
     */
    public static final String CURRENT_USER = "currentUser";

    private final AuthService authService;

    @Override
    public boolean preHandle(HttpServletRequest request, @Nullable HttpServletResponse response, @Nullable Object handler) {
        String token = null;
        if (request.getCookies() != null) {
            for (Cookie cookie : request.getCookies()) {
                if ("session_token".equals(cookie.getName())) {
                    token = cookie.getValue();
                    break;
                }
            }
        }
        User user = authService.me(token);
        // 管理员接口只允许 role 为 1 的用户
        if (request.getRequestURI().startsWith("/api/admin/")
                && (user.getRole() == null || user.getRole() != 1)) {
            throw new BusinessException(403, "无权限访问");
        }
        request.setAttribute(CURRENT_USER, user);
        return true;
    }
}
