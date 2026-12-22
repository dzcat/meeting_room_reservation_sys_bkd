package zpr.mrrs.bkd.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 提交预定申请请求参数
 */
@Data
public class BookingRequest {

    /**
     * 会议室 id，必填
     */
    @NotNull(message = "会议室不能为空")
    private Long roomId;

    /**
     * 开始时间，必填
     */
    @NotNull(message = "开始时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTime;

    /**
     * 结束时间，必填
     */
    @NotNull(message = "结束时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;

    /**
     * 会议用途，选填，不超过 255 位
     */
    @Size(max = 255, message = "会议用途不能超过255位")
    private String purpose;

    /**
     * 参会人数，选填
     */
    private Integer participantNum;
}
