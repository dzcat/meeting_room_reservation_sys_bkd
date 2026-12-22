package zpr.mrrs.bkd.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import zpr.mrrs.bkd.entity.MeetingBook;
import zpr.mrrs.bkd.entity.MeetingRoom;
import zpr.mrrs.bkd.entity.User;

import java.time.LocalDateTime;

/**
 * 返回给前端的预定信息
 */
@Data
public class BookingVO {

    /**
     * 主键
     */
    private Long id;

    /**
     * 申请人 id
     */
    private Long userId;

    /**
     * 申请人登录名
     */
    private String username;

    /**
     * 申请人真实姓名
     */
    private String realName;

    /**
     * 会议室 id
     */
    private Long roomId;

    /**
     * 会议室名称
     */
    private String roomName;

    /**
     * 开始时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTime;

    /**
     * 结束时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;

    /**
     * 会议用途
     */
    private String purpose;

    /**
     * 参会人数
     */
    private Integer participantNum;

    /**
     * 状态，0 待审核，1 审核通过，2 审核驳回，3 已取消，4 已完成
     */
    private Integer status;

    /**
     * 审核意见，驳回时为必填理由
     */
    private String auditMsg;

    /**
     * 审核时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime auditTime;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;

    /**
     * 由预定实体转换成返回对象，申请人信息与会议室名称由调用方传入
     *
     * @param booking 预定实体
     * @param user 申请人
     * @param room 会议室
     * @return 预定信息对象
     */
    public static BookingVO from(MeetingBook booking, User user, MeetingRoom room) {
        BookingVO vo = new BookingVO();
        vo.setId(booking.getId());
        vo.setUserId(booking.getUserId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setRoomId(booking.getRoomId());
        vo.setRoomName(room.getRoomName());
        vo.setStartTime(booking.getStartTime());
        vo.setEndTime(booking.getEndTime());
        vo.setPurpose(booking.getPurpose());
        vo.setParticipantNum(booking.getParticipantNum());
        vo.setStatus(booking.getStatus());
        vo.setAuditMsg(booking.getAuditMsg());
        vo.setAuditTime(booking.getAuditTime());
        vo.setCreateTime(booking.getCreateTime());
        vo.setUpdateTime(booking.getUpdateTime());
        return vo;
    }
}
