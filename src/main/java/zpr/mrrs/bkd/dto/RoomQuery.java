package zpr.mrrs.bkd.dto;

import lombok.Data;

/**
 * 会议室分页查询条件
 * 未传或为空的条件不参与筛选
 */
@Data
public class RoomQuery {

    /**
     * 页码，从 1 开始，默认 1
     */
    private int page = 1;

    /**
     * 每页条数，默认 10
     */
    private int size = 10;

    /**
     * 会议室名称，精确匹配
     */
    private String roomName;

    /**
     * 所在位置，精确匹配
     */
    private String location;

    /**
     * 设备，多个用逗号分隔，同时包含这些设备
     */
    private String equipment;

    /**
     * 容纳人数，精确匹配
     */
    private Integer capacity;

    /**
     * 容纳人数下限，筛选 capacity 大于等于该值的会议室
     */
    private Integer minCapacity;

    /**
     * 状态，0 停用，1 启用，仅管理员有效
     */
    private Integer status;
}
