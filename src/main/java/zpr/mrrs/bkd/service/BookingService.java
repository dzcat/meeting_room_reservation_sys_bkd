package zpr.mrrs.bkd.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import zpr.mrrs.bkd.common.BusinessException;
import zpr.mrrs.bkd.common.PageResult;
import zpr.mrrs.bkd.dto.AuditRequest;
import zpr.mrrs.bkd.dto.BookingRequest;
import zpr.mrrs.bkd.dto.BookingVO;
import zpr.mrrs.bkd.entity.MeetingBook;
import zpr.mrrs.bkd.entity.MeetingRoom;
import zpr.mrrs.bkd.entity.User;
import zpr.mrrs.bkd.repository.MeetingBookRepository;
import zpr.mrrs.bkd.repository.MeetingRoomRepository;
import zpr.mrrs.bkd.repository.UserRepository;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 预定相关业务
 */
@Service
@RequiredArgsConstructor
public class BookingService {

    private final MeetingBookRepository bookingRepository;
    private final MeetingRoomRepository roomRepository;
    private final UserRepository userRepository;

    /**
     * 提交预定申请
     * 事务开头锁定对应会议室行，再校验冲突并保存，避免并发重复提交
     *
     * @param request 预定请求参数
     * @param currentUser 当前登录用户
     * @return 提交后的预定信息
     * @throws BusinessException 会议室不可用、时间不合法或时间冲突时抛出业务异常
     */
    @Transactional
    public BookingVO submit(BookingRequest request, User currentUser) {
        MeetingRoom room = roomRepository.findByIdForUpdate(request.getRoomId())
                .orElseThrow(() -> new BusinessException(400, "会议室不存在或已停用"));
        if (!Integer.valueOf(1).equals(room.getStatus())) {
            throw new BusinessException(400, "会议室不存在或已停用");
        }
        if (!request.getEndTime().isAfter(request.getStartTime())) {
            throw new BusinessException(400, "结束时间必须晚于开始时间");
        }
        LocalDateTime now = LocalDateTime.now();
        if (request.getStartTime().isBefore(now)) {
            throw new BusinessException(400, "开始时间不能早于当前时间");
        }
        if (bookingRepository.countConflicts(room.getId(), request.getStartTime(), request.getEndTime()) > 0) {
            throw new BusinessException(409, "该时间段与已有预定冲突，请更换时间或会议室");
        }
        MeetingBook booking = new MeetingBook();
        booking.setUserId(currentUser.getId());
        booking.setRoomId(room.getId());
        booking.setStartTime(request.getStartTime());
        booking.setEndTime(request.getEndTime());
        booking.setPurpose(request.getPurpose());
        booking.setParticipantNum(request.getParticipantNum());
        booking.setStatus(0);
        booking.setCreateTime(now);
        booking.setUpdateTime(now);
        MeetingBook saved = bookingRepository.save(booking);
        return BookingVO.from(saved, currentUser, room);
    }

    /**
     * 分页查询预定
     * 普通用户只查本人的预定，管理员查全部
     *
     * @param page 页码，从 1 开始
     * @param size 每页条数
     * @param currentUser 当前登录用户
     * @return 分页结果
     */
    public PageResult<BookingVO> my(int page, int size, User currentUser) {
        int pageNumber = Math.max(page, 1);
        int pageSize = size < 1 ? 10 : size;
        PageRequest pageable = PageRequest.of(pageNumber - 1, pageSize,
                Sort.by(Sort.Direction.DESC, "createTime"));
        boolean admin = currentUser.getRole() != null && currentUser.getRole() == 1;
        Page<MeetingBook> result = admin
                ? bookingRepository.findAll(pageable)
                : bookingRepository.findByUserId(currentUser.getId(), pageable);
        if (result.isEmpty()) {
            return new PageResult<>(List.of(), result.getTotalElements(), pageNumber, pageSize);
        }
        Set<Long> userIds = result.getContent().stream()
                .map(MeetingBook::getUserId).collect(Collectors.toSet());
        Map<Long, User> users = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        Set<Long> roomIds = result.getContent().stream()
                .map(MeetingBook::getRoomId).collect(Collectors.toSet());
        Map<Long, MeetingRoom> rooms = roomRepository.findAllById(roomIds).stream()
                .collect(Collectors.toMap(MeetingRoom::getId, Function.identity()));
        List<BookingVO> list = result.getContent().stream()
                .map(b -> BookingVO.from(b, users.get(b.getUserId()), rooms.get(b.getRoomId())))
                .toList();
        return new PageResult<>(list, result.getTotalElements(), pageNumber, pageSize);
    }

    /**
     * 查询时间范围内的预定
     * 返回待审核、审核通过、已完成的预定，按预定时间段与查询范围是否有交集判断
     *
     * @param start 开始时间字符串，格式 yyyy-MM-dd HH:mm:ss
     * @param end 结束时间字符串，格式 yyyy-MM-dd HH:mm:ss
     * @return 预定列表，按开始时间升序
     * @throws BusinessException 时间缺失、格式不合法或结束时间不晚于开始时间时抛出业务异常
     */
    public List<BookingVO> schedule(String start, String end) {
        if (!StringUtils.hasText(start) || !StringUtils.hasText(end)) {
            throw new BusinessException(400, "开始时间和结束时间不能为空");
        }
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        LocalDateTime startTime;
        LocalDateTime endTime;
        try {
            startTime = LocalDateTime.parse(start, formatter);
            endTime = LocalDateTime.parse(end, formatter);
        } catch (DateTimeParseException e) {
            throw new BusinessException(400, "时间格式应为yyyy-MM-dd HH:mm:ss");
        }
        if (!endTime.isAfter(startTime)) {
            throw new BusinessException(400, "结束时间必须晚于开始时间");
        }
        List<MeetingBook> list = bookingRepository.findSchedule(startTime, endTime);
        if (list.isEmpty()) {
            return List.of();
        }
        Set<Long> userIds = list.stream()
                .map(MeetingBook::getUserId).collect(Collectors.toSet());
        Map<Long, User> users = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        Set<Long> roomIds = list.stream()
                .map(MeetingBook::getRoomId).collect(Collectors.toSet());
        Map<Long, MeetingRoom> rooms = roomRepository.findAllById(roomIds).stream()
                .collect(Collectors.toMap(MeetingRoom::getId, Function.identity()));
        return list.stream()
                .map(b -> BookingVO.from(b, users.get(b.getUserId()), rooms.get(b.getRoomId())))
                .toList();
    }

    /**
     * 取消本人的预定
     * 只有尚未开始的待审核或审核通过预定可以取消
     *
     * @param id 预定 id
     * @param currentUser 当前登录用户
     * @throws BusinessException 预定不存在、非本人预定或当前状态不能取消时抛出业务异常
     */
    @Transactional
    public void cancel(Long id, User currentUser) {
        MeetingBook booking = bookingRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "预定不存在"));
        if (!booking.getUserId().equals(currentUser.getId())) {
            throw new BusinessException(403, "无权限操作该预定");
        }
        Integer status = booking.getStatus();
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(409, "当前状态不能取消");
        }
        if (!booking.getStartTime().isAfter(LocalDateTime.now())) {
            throw new BusinessException(409, "预定已开始，不能取消");
        }
        booking.setStatus(3);
        booking.setUpdateTime(LocalDateTime.now());
        bookingRepository.save(booking);
    }

    /**
     * 审核预定
     * 只有待审核的预定可以审核，驳回时必须填写理由
     * 审核前先锁定预定行，通过时再锁定会议室行后重新校验冲突
     *
     * @param id 预定 id
     * @param request 审核请求参数
     * @return 审核后的预定信息
     * @throws BusinessException 预定不存在、已处理、参数不合法或时间冲突时抛出业务异常
     */
    @Transactional
    public BookingVO audit(Long id, AuditRequest request) {
        MeetingBook booking = bookingRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new BusinessException(404, "预定不存在"));
        if (!Integer.valueOf(0).equals(booking.getStatus())) {
            throw new BusinessException(409, "该预定已处理");
        }
        Integer status = request.getStatus();
        if (status == null || (status != 1 && status != 2)) {
            throw new BusinessException(400, "审核状态只能为1或2");
        }
        LocalDateTime now = LocalDateTime.now();
        if (status == 2) {
            if (!StringUtils.hasText(request.getAuditMsg())) {
                throw new BusinessException(400, "驳回理由不能为空");
            }
        } else {
            if (!booking.getEndTime().isAfter(now)) {
                throw new BusinessException(409, "预定时间已结束，不能通过审核");
            }
            // 先锁会议室行再查冲突，和提交预定使用同一把锁
            roomRepository.findByIdForUpdate(booking.getRoomId())
                    .orElseThrow(() -> new BusinessException(404, "会议室不存在"));
            if (bookingRepository.countConflictsExcluding(booking.getRoomId(),
                    booking.getStartTime(), booking.getEndTime(), booking.getId()) > 0) {
                throw new BusinessException(409, "该时间段与其他有效预定冲突");
            }
        }
        booking.setStatus(status);
        booking.setAuditMsg(request.getAuditMsg());
        booking.setAuditTime(now);
        booking.setUpdateTime(now);
        MeetingBook saved = bookingRepository.save(booking);
        User user = userRepository.findById(saved.getUserId())
                .orElseThrow(() -> new BusinessException(404, "用户不存在"));
        MeetingRoom room = roomRepository.findById(saved.getRoomId())
                .orElseThrow(() -> new BusinessException(404, "会议室不存在"));
        return BookingVO.from(saved, user, room);
    }

    /**
     * 定时处理已结束的预定
     * 审核通过且已结束的置为已完成，待审核且已结束的置为已取消
     * 应用启动 5 秒后先执行一次，之后每 5 分钟执行一次
     */
    @Scheduled(fixedDelay = 300000, initialDelay = 5000)
    @Transactional
    public void updateFinishedBookings() {
        LocalDateTime now = LocalDateTime.now();
        bookingRepository.completeFinished(now);
        bookingRepository.cancelExpiredPending(now);
    }
}
