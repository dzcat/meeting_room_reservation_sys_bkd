package zpr.mrrs.bkd.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import zpr.mrrs.bkd.common.PageResult;
import zpr.mrrs.bkd.common.Result;
import zpr.mrrs.bkd.config.AuthInterceptor;
import zpr.mrrs.bkd.dto.AuditRequest;
import zpr.mrrs.bkd.dto.BookingRequest;
import zpr.mrrs.bkd.dto.BookingVO;
import zpr.mrrs.bkd.entity.User;
import zpr.mrrs.bkd.service.BookingService;

import java.util.List;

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

    /**
     * 分页查询预定
     * 普通用户查本人的预定，管理员查全部
     *
     * @param page 页码，从 1 开始
     * @param size 每页条数
     * @param currentUser 当前登录用户
     * @return 统一返回结果，data 为分页结果
     */
    @GetMapping("/booking/my")
    public Result<PageResult<BookingVO>> my(@RequestParam(defaultValue = "1") int page,
                                            @RequestParam(defaultValue = "10") int size,
                                            @RequestAttribute(AuthInterceptor.CURRENT_USER) User currentUser) {
        return Result.ok(bookingService.my(page, size, currentUser));
    }

    /**
     * 取消本人的预定
     *
     * @param id 预定 id
     * @param currentUser 当前登录用户
     * @return 统一返回结果，data 为空
     */
    @PostMapping("/booking/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id,
                               @RequestAttribute(AuthInterceptor.CURRENT_USER) User currentUser) {
        bookingService.cancel(id, currentUser);
        return Result.ok();
    }

    /**
     * 审核预定
     * 只有待审核的预定可以审核，驳回时必须填写理由
     *
     * @param id 预定 id
     * @param request 审核请求参数
     * @return 统一返回结果，data 为审核后的预定信息
     */
    @PostMapping("/admin/booking/{id}/audit")
    public Result<BookingVO> audit(@PathVariable Long id, @Valid @RequestBody AuditRequest request) {
        return Result.ok(bookingService.audit(id, request));
    }

    /**
     * 查询时间范围内的预定
     * 登录用户均可访问，返回待审核、审核通过、已完成的预定，用于前端画会议室占用时间线
     *
     * @param startTime 开始时间，格式 yyyy-MM-dd HH:mm:ss
     * @param endTime 结束时间，格式 yyyy-MM-dd HH:mm:ss
     * @return 统一返回结果，data 为预定列表
     */
    @GetMapping("/booking/schedule")
    public Result<List<BookingVO>> schedule(@RequestParam(required = false) String startTime,
                                           @RequestParam(required = false) String endTime) {
        return Result.ok(bookingService.schedule(startTime, endTime));
    }
}
