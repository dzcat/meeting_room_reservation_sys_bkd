package zpr.mrrs.bkd.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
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
import zpr.mrrs.bkd.dto.NoticeRequest;
import zpr.mrrs.bkd.dto.NoticeVO;
import zpr.mrrs.bkd.entity.User;
import zpr.mrrs.bkd.service.NoticeService;

/**
 * 公告接口
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class NoticeController {

    private final NoticeService noticeService;

    /**
     * 首页公告分页查询
     * 只返回已发布的公告，无需登录
     *
     * @param page 页码，从 1 开始
     * @param size 每页条数
     * @return 统一返回结果，data 为分页结果
     */
    @GetMapping("/notices")
    public Result<PageResult<NoticeVO>> pagePublished(@RequestParam(defaultValue = "1") int page,
                                                      @RequestParam(defaultValue = "10") int size) {
        return Result.ok(noticeService.pagePublished(page, size));
    }

    /**
     * 管理员公告分页查询
     * 不传状态查全部，传了按状态筛选
     *
     * @param status 状态，0 已下架，1 已发布，可为空
     * @param page 页码，从 1 开始
     * @param size 每页条数
     * @return 统一返回结果，data 为分页结果
     */
    @GetMapping("/admin/notices")
    public Result<PageResult<NoticeVO>> pageAdmin(@RequestParam(required = false) Integer status,
                                                  @RequestParam(defaultValue = "1") int page,
                                                  @RequestParam(defaultValue = "10") int size) {
        return Result.ok(noticeService.pageAdmin(status, page, size));
    }

    /**
     * 新增或编辑公告
     * 传 id 为编辑，不传为新增，未传的状态默认 1 已发布
     *
     * @param request 公告请求参数
     * @param currentUser 当前登录管理员
     * @return 统一返回结果，data 为保存后的公告信息
     */
    @PostMapping("/admin/notices/save")
    public Result<NoticeVO> save(@Valid @RequestBody NoticeRequest request,
                                 @RequestAttribute(AuthInterceptor.CURRENT_USER) User currentUser) {
        return Result.ok(noticeService.save(request, currentUser));
    }

    /**
     * 删除公告
     *
     * @param id 公告 id
     * @return 统一返回结果，data 为空
     */
    @DeleteMapping("/admin/notices/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        noticeService.delete(id);
        return Result.ok();
    }
}
