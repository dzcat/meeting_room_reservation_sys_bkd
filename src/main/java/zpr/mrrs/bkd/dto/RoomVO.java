package zpr.mrrs.bkd.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import zpr.mrrs.bkd.entity.MeetingRoom;

import java.time.LocalDateTime;

/**
 * 返回给前端的会议室信息
 */
@Data
public class RoomVO {

    /**
     * 主键
     */
    private Long id;

    /**
     * 会议室名称
     */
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
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;

    /**
     * 由会议室实体转换成返回对象
     *
     * @param room 会议室实体
     * @return 会议室信息对象
     */
    public static RoomVO from(MeetingRoom room) {
        RoomVO vo = new RoomVO();
        vo.setId(room.getId());
        vo.setRoomName(room.getRoomName());
        vo.setCapacity(room.getCapacity());
        vo.setLocation(room.getLocation());
        vo.setEquipment(room.getEquipment());
        vo.setStatus(room.getStatus());
        vo.setRemark(room.getRemark());
        vo.setCreateTime(room.getCreateTime());
        vo.setUpdateTime(room.getUpdateTime());
        return vo;
    }
}
