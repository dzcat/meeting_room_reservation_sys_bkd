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
import org.springframework.web.bind.annotation.RestController;
import zpr.mrrs.bkd.common.PageResult;
import zpr.mrrs.bkd.common.Result;
import zpr.mrrs.bkd.config.AuthInterceptor;
import zpr.mrrs.bkd.dto.RoomQuery;
import zpr.mrrs.bkd.dto.RoomRequest;
import zpr.mrrs.bkd.dto.RoomVO;
import zpr.mrrs.bkd.entity.User;
import zpr.mrrs.bkd.service.RoomService;

/**
 * 会议室接口
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class RoomController {

    private final RoomService roomService;

    /**
     * 分页查询会议室
     *
     * @param query 查询条件
     * @param currentUser 当前登录用户
     * @return 统一返回结果，data 为分页结果
     */
    @GetMapping("/rooms")
    public Result<PageResult<RoomVO>> page(RoomQuery query,
                                           @RequestAttribute(AuthInterceptor.CURRENT_USER) User currentUser) {
        return Result.ok(roomService.page(query, currentUser));
    }

    /**
     * 查询会议室详情
     *
     * @param id 会议室 id
     * @param currentUser 当前登录用户
     * @return 统一返回结果，data 为会议室信息
     */
    @GetMapping("/rooms/{id}")
    public Result<RoomVO> detail(@PathVariable Long id,
                                 @RequestAttribute(AuthInterceptor.CURRENT_USER) User currentUser) {
        return Result.ok(roomService.detail(id, currentUser));
    }

    /**
     * 新增或编辑会议室
     * 传 id 为编辑，不传为新增，未传的字段按空值处理
     *
     * @param request 会议室请求参数
     * @return 统一返回结果，data 为保存后的会议室信息
     */
    @PostMapping("/admin/rooms/save")
    public Result<RoomVO> save(@Valid @RequestBody RoomRequest request) {
        return Result.ok(roomService.save(request));
    }

    /**
     * 删除会议室
     *
     * @param id 会议室 id
     * @return 统一返回结果，data 为空
     */
    @DeleteMapping("/admin/rooms/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        roomService.delete(id);
        return Result.ok();
    }
}
