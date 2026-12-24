package zpr.mrrs.bkd.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import zpr.mrrs.bkd.common.PageResult;
import zpr.mrrs.bkd.dto.NoticeVO;
import zpr.mrrs.bkd.entity.Notice;
import zpr.mrrs.bkd.entity.User;
import zpr.mrrs.bkd.repository.NoticeRepository;
import zpr.mrrs.bkd.repository.UserRepository;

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
}
