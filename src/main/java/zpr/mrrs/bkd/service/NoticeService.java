package zpr.mrrs.bkd.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import zpr.mrrs.bkd.common.BusinessException;
import zpr.mrrs.bkd.common.PageResult;
import zpr.mrrs.bkd.dto.NoticeRequest;
import zpr.mrrs.bkd.dto.NoticeVO;
import zpr.mrrs.bkd.entity.Notice;
import zpr.mrrs.bkd.entity.User;
import zpr.mrrs.bkd.repository.NoticeRepository;
import zpr.mrrs.bkd.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 公告相关业务
 */
@Service
@RequiredArgsConstructor
public class NoticeService {

    private final NoticeRepository noticeRepository;
    private final UserRepository userRepository;

    /**
     * 首页公告分页查询
     * 只返回已发布的公告，按发布时间倒序
     *
     * @param page 页码，从 1 开始
     * @param size 每页条数
     * @return 分页结果
     */
    public PageResult<NoticeVO> pagePublished(int page, int size) {
        int pageNumber = Math.max(page, 1);
        int pageSize = size < 1 ? 10 : size;
        Page<Notice> result = noticeRepository.findByStatus(1,
                PageRequest.of(pageNumber - 1, pageSize, Sort.by(Sort.Direction.DESC, "publishTime")));
        if (result.isEmpty()) {
            return new PageResult<>(List.of(), result.getTotalElements(), pageNumber, pageSize);
        }
        Set<Long> userIds = result.getContent().stream()
                .map(Notice::getUserId).collect(Collectors.toSet());
        Map<Long, User> users = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        List<NoticeVO> list = result.getContent().stream()
                .map(n -> {
                    User publisher = users.get(n.getUserId());
                    String publisherName = StringUtils.hasText(publisher.getRealName())
                            ? publisher.getRealName() : publisher.getUsername();
                    return NoticeVO.from(n, publisherName);
                })
                .toList();
        return new PageResult<>(list, result.getTotalElements(), pageNumber, pageSize);
    }

    /**
     * 管理员公告分页查询
     * 不传状态查全部，传了按状态筛选，按发布时间倒序
     *
     * @param status 状态，0 已下架，1 已发布，可为空
     * @param page 页码，从 1 开始
     * @param size 每页条数
     * @return 分页结果
     */
    public PageResult<NoticeVO> pageAdmin(Integer status, int page, int size) {
        int pageNumber = Math.max(page, 1);
        int pageSize = size < 1 ? 10 : size;
        PageRequest pageable = PageRequest.of(pageNumber - 1, pageSize,
                Sort.by(Sort.Direction.DESC, "publishTime"));
        Page<Notice> result = status == null
                ? noticeRepository.findAll(pageable)
                : noticeRepository.findByStatus(status, pageable);
        if (result.isEmpty()) {
            return new PageResult<>(List.of(), result.getTotalElements(), pageNumber, pageSize);
        }
        Set<Long> userIds = result.getContent().stream()
                .map(Notice::getUserId).collect(Collectors.toSet());
        Map<Long, User> users = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        List<NoticeVO> list = result.getContent().stream()
                .map(n -> {
                    User publisher = users.get(n.getUserId());
                    String publisherName = StringUtils.hasText(publisher.getRealName())
                            ? publisher.getRealName() : publisher.getUsername();
                    return NoticeVO.from(n, publisherName);
                })
                .toList();
        return new PageResult<>(list, result.getTotalElements(), pageNumber, pageSize);
    }

    /**
     * 新增或编辑公告
     * 传 id 为编辑，不传为新增，未传的状态默认 1 已发布
     *
     * @param request 公告请求参数
     * @param user 当前登录管理员
     * @return 保存后的公告信息
     * @throws BusinessException 非管理员、公告不存在或状态不合法时抛出业务异常
     */
    @Transactional
    public NoticeVO save(NoticeRequest request, User user) {
        if (user.getRole() == null || user.getRole() != 1) {
            throw new BusinessException(403, "无权限访问");
        }
        if (request.getStatus() != null && request.getStatus() != 0 && request.getStatus() != 1) {
            throw new BusinessException(400, "公告状态只能为0或1");
        }
        // 数据库 datetime 不带小数秒，这里先去掉纳秒，避免返回值和库里存的值差一秒
        LocalDateTime now = LocalDateTime.now().withNano(0);
        Notice notice;
        if (request.getId() == null) {
            notice = new Notice();
            notice.setUserId(user.getId());
            notice.setPublishTime(now);
        } else {
            notice = noticeRepository.findById(request.getId())
                    .orElseThrow(() -> new BusinessException(404, "公告不存在"));
        }
        notice.setTitle(request.getTitle());
        notice.setContent(request.getContent());
        notice.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        notice.setUpdateTime(now);
        Notice saved = noticeRepository.save(notice);
        User publisher = userRepository.findById(saved.getUserId())
                .orElseThrow(() -> new BusinessException(404, "用户不存在"));
        String publisherName = StringUtils.hasText(publisher.getRealName())
                ? publisher.getRealName() : publisher.getUsername();
        return NoticeVO.from(saved, publisherName);
    }

    /**
     * 删除公告
     *
     * @param id 公告 id
     * @throws BusinessException 公告不存在时抛出 404 业务异常
     */
    @Transactional
    public void delete(Long id) {
        Notice notice = noticeRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "公告不存在"));
        noticeRepository.delete(notice);
    }
}
