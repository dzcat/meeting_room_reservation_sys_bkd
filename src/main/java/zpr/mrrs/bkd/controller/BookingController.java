package zpr.mrrs.bkd.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import zpr.mrrs.bkd.common.Result;
import zpr.mrrs.bkd.config.AuthInterceptor;
import zpr.mrrs.bkd.dto.BookingRequest;
import zpr.mrrs.bkd.dto.BookingVO;
import zpr.mrrs.bkd.entity.User;
import zpr.mrrs.bkd.service.BookingService;

/**
 * 预定接口
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    /**
     * 提交预定申请
     *
     * @param request 预定请求参数
     * @param currentUser 当前登录用户
     * @return 统一返回结果，data 为提交后的预定信息
     */
    @PostMapping("/booking")
    public Result<BookingVO> submit(@Valid @RequestBody BookingRequest request,
                                    @RequestAttribute(AuthInterceptor.CURRENT_USER) User currentUser) {
        return Result.ok(bookingService.submit(request, currentUser));
    }
}
