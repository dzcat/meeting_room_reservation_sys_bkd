package zpr.mrrs.bkd.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import zpr.mrrs.bkd.common.BusinessException;
import zpr.mrrs.bkd.dto.BookingRequest;
import zpr.mrrs.bkd.dto.BookingVO;
import zpr.mrrs.bkd.entity.MeetingBook;
import zpr.mrrs.bkd.entity.MeetingRoom;
import zpr.mrrs.bkd.entity.User;
import zpr.mrrs.bkd.repository.MeetingBookRepository;
import zpr.mrrs.bkd.repository.MeetingRoomRepository;

import java.time.LocalDateTime;

/**
 * 预定相关业务
 */
@Service
@RequiredArgsConstructor
public class BookingService {

    private final MeetingBookRepository bookingRepository;
    private final MeetingRoomRepository roomRepository;

    /**
     * 提交预定申请
     * 只做普通的冲突校验，暂不处理并发重复提交
     *
     * @param request 预定请求参数
     * @param currentUser 当前登录用户
     * @return 提交后的预定信息
     * @throws BusinessException 会议室不可用、时间不合法或时间冲突时抛出业务异常
     */
    @Transactional
    public BookingVO submit(BookingRequest request, User currentUser) {
        MeetingRoom room = roomRepository.findById(request.getRoomId())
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
}
