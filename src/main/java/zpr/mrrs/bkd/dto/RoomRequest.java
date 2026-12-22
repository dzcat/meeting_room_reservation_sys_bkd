package zpr.mrrs.bkd.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新增或编辑会议室请求参数
 * 传 id 时为编辑，不传 id 时为新增，未传的字段按空值处理
 */
@Data
public class RoomRequest {

    /**
     * 会议室 id，编辑时传，新增时不传
     */
    private Long id;

    /**
     * 会议室名称
     */
    @Size(max = 100, message = "会议室名称不能超过100位")
    private String roomName;

    /**
     * 容纳人数
     */
    private Integer capacity;

    /**
     * 所在位置
     */
    @Size(max = 100, message = "所在位置不能超过100位")
    private String location;

    /**
     * 可用设备，逗号分隔
     */
    @Size(max = 255, message = "可用设备不能超过255位")
    private String equipment;

    /**
     * 状态，0 停用，1 启用
     */
    private Integer status;

    /**
     * 备注
     */
    @Size(max = 500, message = "备注不能超过500位")
    private String remark;
}
