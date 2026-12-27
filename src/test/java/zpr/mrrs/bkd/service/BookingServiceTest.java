package zpr.mrrs.bkd.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import zpr.mrrs.bkd.common.BusinessException;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 预定业务核心规则单元测试，使用 Mockito 模拟仓库
 */
@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    private MeetingBookRepository bookingRepository;

    @Mock
    private MeetingRoomRepository roomRepository;

    @Mock
    private UserRepository userRepository;

    private BookingService bookingService;

    @BeforeEach
    void setUp() {
        bookingService = new BookingService(bookingRepository, roomRepository, userRepository);
    }

    @Test
    void submitSuccessLocksRoomAndSavesPendingBooking() {
        User user = testUser(7L);
        MeetingRoom room = testRoom(11L, 1);
        LocalDateTime start = LocalDateTime.now().plusHours(1).withNano(0);
        LocalDateTime end = start.plusHours(1);
        BookingRequest request = bookingRequest(room.getId(), start, end);
        request.setPurpose("项目周会");
        request.setParticipantNum(5);
        when(roomRepository.findByIdForUpdate(room.getId())).thenReturn(Optional.of(room));
        when(bookingRepository.countConflicts(room.getId(), start, end)).thenReturn(0L);
        when(bookingRepository.save(any(MeetingBook.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BookingVO result = bookingService.submit(request, user);

        assertEquals(0, result.getStatus());
        assertEquals(user.getId(), result.getUserId());
        assertEquals(room.getId(), result.getRoomId());
        assertEquals(start, result.getStartTime());
        assertEquals(end, result.getEndTime());
        verify(roomRepository).findByIdForUpdate(room.getId());
        verify(bookingRepository).save(any(MeetingBook.class));
    }

    @Test
    void submitRejectsMissingRoom() {
        when(roomRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());
        LocalDateTime start = LocalDateTime.now().plusHours(1);
        BookingRequest request = bookingRequest(99L, start, start.plusHours(1));

        BusinessException e = assertThrows(BusinessException.class,
                () -> bookingService.submit(request, testUser(7L)));

        assertEquals(400, e.getCode());
        verify(bookingRepository, never()).save(any(MeetingBook.class));
    }

    @Test
    void submitRejectsDisabledRoom() {
        MeetingRoom room = testRoom(11L, 0);
        when(roomRepository.findByIdForUpdate(room.getId())).thenReturn(Optional.of(room));
        LocalDateTime start = LocalDateTime.now().plusHours(1);
        BookingRequest request = bookingRequest(room.getId(), start, start.plusHours(1));

        BusinessException e = assertThrows(BusinessException.class,
                () -> bookingService.submit(request, testUser(7L)));

        assertEquals(400, e.getCode());
        verify(bookingRepository, never()).save(any(MeetingBook.class));
    }

    @Test
    void submitRejectsEndNotAfterStart() {
        MeetingRoom room = testRoom(11L, 1);
        when(roomRepository.findByIdForUpdate(room.getId())).thenReturn(Optional.of(room));
        LocalDateTime start = LocalDateTime.now().plusHours(1).withNano(0);
        BookingRequest request = bookingRequest(room.getId(), start, start);

        BusinessException e = assertThrows(BusinessException.class,
                () -> bookingService.submit(request, testUser(7L)));

        assertEquals(400, e.getCode());
        verify(bookingRepository, never()).save(any(MeetingBook.class));
    }

    @Test
    void submitRejectsStartInPast() {
        MeetingRoom room = testRoom(11L, 1);
        when(roomRepository.findByIdForUpdate(room.getId())).thenReturn(Optional.of(room));
        LocalDateTime start = LocalDateTime.now().minusMinutes(5);
        BookingRequest request = bookingRequest(room.getId(), start, start.plusHours(1));

        BusinessException e = assertThrows(BusinessException.class,
                () -> bookingService.submit(request, testUser(7L)));

        assertEquals(400, e.getCode());
        verify(bookingRepository, never()).save(any(MeetingBook.class));
    }

    @Test
    void submitRejectsTimeConflict() {
        MeetingRoom room = testRoom(11L, 1);
        LocalDateTime start = LocalDateTime.now().plusHours(1).withNano(0);
        LocalDateTime end = start.plusHours(1);
        when(roomRepository.findByIdForUpdate(room.getId())).thenReturn(Optional.of(room));
        when(bookingRepository.countConflicts(room.getId(), start, end)).thenReturn(1L);
        BookingRequest request = bookingRequest(room.getId(), start, end);

        BusinessException e = assertThrows(BusinessException.class,
                () -> bookingService.submit(request, testUser(7L)));

        assertEquals(409, e.getCode());
        verify(bookingRepository, never()).save(any(MeetingBook.class));
    }

    @Test
    void auditRejectsMissingBooking() {
        when(bookingRepository.findByIdForUpdate(1L)).thenReturn(Optional.empty());

        BusinessException e = assertThrows(BusinessException.class,
                () -> bookingService.audit(1L, auditRequest(1, null)));

        assertEquals(404, e.getCode());
        verifyNoInteractions(roomRepository);
    }

    @Test
    void auditRejectsProcessedBooking() {
        MeetingBook booking = pendingBooking(100L);
        booking.setStatus(1);
        when(bookingRepository.findByIdForUpdate(booking.getId())).thenReturn(Optional.of(booking));

        BusinessException e = assertThrows(BusinessException.class,
                () -> bookingService.audit(booking.getId(), auditRequest(1, null)));

        assertEquals(409, e.getCode());
        verifyNoInteractions(roomRepository);
    }

    @Test
    void auditRejectsInvalidAuditStatus() {
        MeetingBook booking = pendingBooking(100L);
        when(bookingRepository.findByIdForUpdate(booking.getId())).thenReturn(Optional.of(booking));

        BusinessException e = assertThrows(BusinessException.class,
                () -> bookingService.audit(booking.getId(), auditRequest(9, "x")));

        assertEquals(400, e.getCode());
        verifyNoInteractions(roomRepository);
    }

    @Test
    void auditRejectsRejectWithoutReason() {
        MeetingBook booking = pendingBooking(100L);
        when(bookingRepository.findByIdForUpdate(booking.getId())).thenReturn(Optional.of(booking));

        BusinessException e = assertThrows(BusinessException.class,
                () -> bookingService.audit(booking.getId(), auditRequest(2, "   ")));

        assertEquals(400, e.getCode());
        verify(bookingRepository, never()).save(any(MeetingBook.class));
        verifyNoInteractions(roomRepository);
    }

    @Test
    void auditRejectsApproveEndedBooking() {
        MeetingBook booking = pendingBooking(100L);
        LocalDateTime end = LocalDateTime.now().minusMinutes(1).withNano(0);
        booking.setStartTime(end.minusHours(1));
        booking.setEndTime(end);
        when(bookingRepository.findByIdForUpdate(booking.getId())).thenReturn(Optional.of(booking));

        BusinessException e = assertThrows(BusinessException.class,
                () -> bookingService.audit(booking.getId(), auditRequest(1, null)));

        assertEquals(409, e.getCode());
        verify(bookingRepository, never()).save(any(MeetingBook.class));
        verifyNoInteractions(roomRepository);
    }

    @Test
    void auditRejectsApproveConflictWithLockedRoom() {
        MeetingBook booking = pendingBooking(100L);
        MeetingRoom room = testRoom(booking.getRoomId(), 1);
        when(bookingRepository.findByIdForUpdate(booking.getId())).thenReturn(Optional.of(booking));
        when(roomRepository.findByIdForUpdate(booking.getRoomId())).thenReturn(Optional.of(room));
        when(bookingRepository.countConflictsExcluding(booking.getRoomId(),
                booking.getStartTime(), booking.getEndTime(), booking.getId())).thenReturn(1L);

        BusinessException e = assertThrows(BusinessException.class,
                () -> bookingService.audit(booking.getId(), auditRequest(1, null)));

        assertEquals(409, e.getCode());
        verify(roomRepository).findByIdForUpdate(booking.getRoomId());
        verify(bookingRepository, never()).save(any(MeetingBook.class));
    }

    @Test
    void auditRejectSuccessOnlyLocksBooking() {
        User user = testUser(7L);
        MeetingBook booking = pendingBooking(100L);
        MeetingRoom room = testRoom(booking.getRoomId(), 1);
        when(bookingRepository.findByIdForUpdate(booking.getId())).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any(MeetingBook.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(roomRepository.findById(room.getId())).thenReturn(Optional.of(room));

        BookingVO result = bookingService.audit(booking.getId(), auditRequest(2, "时间安排不合适"));

        assertEquals(2, result.getStatus());
        assertEquals("时间安排不合适", result.getAuditMsg());
        assertEquals(2, booking.getStatus());
        assertNotNull(booking.getAuditTime());
        verify(bookingRepository).findByIdForUpdate(booking.getId());
        verify(roomRepository, never()).findByIdForUpdate(anyLong());
    }

    @Test
    void auditApproveSuccessLocksBookingAndRoom() {
        User user = testUser(7L);
        MeetingBook booking = pendingBooking(100L);
        MeetingRoom room = testRoom(booking.getRoomId(), 1);
        when(bookingRepository.findByIdForUpdate(booking.getId())).thenReturn(Optional.of(booking));
        when(roomRepository.findByIdForUpdate(booking.getRoomId())).thenReturn(Optional.of(room));
        when(bookingRepository.countConflictsExcluding(booking.getRoomId(),
                booking.getStartTime(), booking.getEndTime(), booking.getId())).thenReturn(0L);
        when(bookingRepository.save(any(MeetingBook.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(roomRepository.findById(room.getId())).thenReturn(Optional.of(room));

        BookingVO result = bookingService.audit(booking.getId(), auditRequest(1, "同意"));

        assertEquals(1, result.getStatus());
        assertEquals("同意", result.getAuditMsg());
        assertEquals(1, booking.getStatus());
        assertNotNull(booking.getAuditTime());
        assertNotNull(booking.getUpdateTime());
        verify(bookingRepository).findByIdForUpdate(booking.getId());
        verify(roomRepository).findByIdForUpdate(booking.getRoomId());
    }

    @Test
    void scheduledTaskCallsBothBulkUpdates() {
        when(bookingRepository.completeFinished(any(LocalDateTime.class))).thenReturn(2);
        when(bookingRepository.cancelExpiredPending(any(LocalDateTime.class))).thenReturn(1);

        bookingService.updateFinishedBookings();

        verify(bookingRepository).completeFinished(any(LocalDateTime.class));
        verify(bookingRepository).cancelExpiredPending(any(LocalDateTime.class));
    }

    private User testUser(Long id) {
        User user = new User();
        user.setId(id);
        user.setUsername("user_" + id);
        user.setRealName("测试用户");
        user.setRole(0);
        user.setStatus(1);
        return user;
    }

    private MeetingRoom testRoom(Long id, Integer status) {
        MeetingRoom room = new MeetingRoom();
        room.setId(id);
        room.setRoomName("测试会议室");
        room.setStatus(status);
        return room;
    }

    private MeetingBook pendingBooking(Long id) {
        LocalDateTime start = LocalDateTime.now().plusHours(2).withNano(0);
        MeetingBook booking = new MeetingBook();
        booking.setId(id);
        booking.setUserId(7L);
        booking.setRoomId(11L);
        booking.setStartTime(start);
        booking.setEndTime(start.plusHours(1));
        booking.setPurpose("项目周会");
        booking.setParticipantNum(5);
        booking.setStatus(0);
        return booking;
    }

    private BookingRequest bookingRequest(Long roomId, LocalDateTime start, LocalDateTime end) {
        BookingRequest request = new BookingRequest();
        request.setRoomId(roomId);
        request.setStartTime(start);
        request.setEndTime(end);
        return request;
    }

    private AuditRequest auditRequest(Integer status, String auditMsg) {
        AuditRequest request = new AuditRequest();
        request.setStatus(status);
        request.setAuditMsg(auditMsg);
        return request;
    }
}
