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
 * 会议室实体，对应 meeting_room 表
 */
@Entity
@Table(name = "meeting_room")
@Getter
@Setter
public class MeetingRoom {

    /**
     * 主键，自增
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 会议室名称
     */
    @Column(name = "room_name")
    private String roomName;

    /**
     * 容纳人数
     */
    private Integer capacity;

    /**
     * 所在位置
     */
    private String location;

    /**
     * 可用设备，逗号分隔
     */
    private String equipment;

    /**
     * 状态，0 停用，1 启用
     */
    private Integer status;

    /**
     * 备注
     */
    private String remark;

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
