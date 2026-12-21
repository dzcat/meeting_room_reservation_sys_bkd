package zpr.mrrs.bkd.controller;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.web.bind.annotation.*;
import zpr.mrrs.bkd.common.Result;
import zpr.mrrs.bkd.config.AuthInterceptor;
import zpr.mrrs.bkd.dto.LoginRequest;
import zpr.mrrs.bkd.dto.ProfileRequest;
import zpr.mrrs.bkd.dto.RegisterRequest;
import zpr.mrrs.bkd.dto.UserVO;
import zpr.mrrs.bkd.entity.User;
import zpr.mrrs.bkd.service.AuthService;

import java.time.Duration;

/**
 * 认证接口
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * 注册普通员工账号
     *
     * @param request 注册请求参数
     * @return 统一返回结果，data 为空
     */
    @PostMapping("/register")
    public Result<Void> register(@Valid @RequestBody RegisterRequest request) {
        authService.register(request);
        return Result.ok();
    }

    /**
     * 登录并写入会话 Cookie
     *
     * @param request 登录请求参数
     * @param response HTTP 响应，用于写 Cookie
     * @return 统一返回结果，data 为用户信息，不含密码
     */
    @PostMapping("/login")
    public Result<UserVO> login(@Valid @RequestBody LoginRequest request, HttpServletResponse response) {
        AuthService.LoginResult result = authService.login(request);
        ResponseCookie cookie = ResponseCookie.from("session_token", result.token())
                .httpOnly(true)
                .path("/")
                .sameSite("Lax")
                .maxAge(Duration.ofHours(AuthService.SESSION_HOURS))
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        return Result.ok(result.user());
    }

    /**
     * 退出登录，删除当前会话并清除 Cookie
     *
     * @param request HTTP 请求，用于读取 Cookie
     * @param response HTTP 响应，用于清除 Cookie
     * @return 统一返回结果，data 为空
     */
    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        String token = null;
        if (request.getCookies() != null) {
            for (Cookie cookie : request.getCookies()) {
                if ("session_token".equals(cookie.getName())) {
                    token = cookie.getValue();
                    break;
                }
            }
        }
        authService.logout(token);
        ResponseCookie cookie = ResponseCookie.from("session_token", "")
                .httpOnly(true)
                .path("/")
                .sameSite("Lax")
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        return Result.ok();
    }

    /**
     * 获取当前登录用户
     *
     * @param currentUser 当前登录用户
     * @return 统一返回结果，data 为用户信息，不含密码
     */
    @GetMapping("/me")
    public Result<UserVO> me(@RequestAttribute(AuthInterceptor.CURRENT_USER) User currentUser) {
        return Result.ok(UserVO.from(currentUser));
    }

    /**
     * 修改当前登录用户的个人资料
     * 只修改真实姓名、手机号和邮箱，用户名与角色不可修改
     *
     * @param request 修改资料请求参数
     * @param currentUser 当前登录用户
     * @return 统一返回结果，data 为更新后的用户信息，不含密码
     */
    @PutMapping("/profile")
    public Result<UserVO> profile(@Valid @RequestBody ProfileRequest request,
                                  @RequestAttribute(AuthInterceptor.CURRENT_USER) User currentUser) {
        return Result.ok(authService.profile(currentUser.getId(), request));
    }
}
