package zpr.mrrs.bkd.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 预定订单实体，对应 meeting_book 表
 */
@Entity
@Table(name = "meeting_book")
@Getter
@Setter
public class MeetingBook {

    /**
     * 主键，自增
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 申请人 id
     */
    @Column(name = "user_id")
    private Long userId;

    /**
     * 会议室 id
     */
    @Column(name = "room_id")
    private Long roomId;

    /**
     * 开始时间
     */
    @Column(name = "start_time")
    private LocalDateTime startTime;

    /**
     * 结束时间
     */
    @Column(name = "end_time")
    private LocalDateTime endTime;

    /**
     * 会议用途
     */
    private String purpose;

    /**
     * 参会人数
     */
    @Column(name = "participant_num")
    private Integer participantNum;

    /**
     * 状态，0 待审核，1 审核通过，2 审核驳回，3 已取消，4 已完成
     */
    private Integer status;

    /**
     * 审核意见，驳回时为必填理由
     */
    @Column(name = "audit_msg")
    private String auditMsg;

    /**
     * 审核时间
     */
    @Column(name = "audit_time")
    private LocalDateTime auditTime;

    /**
     * 创建时间
     */
    @Column(name = "create_time")
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @Column(name = "update_time")
    private LocalDateTime updateTime;
}
