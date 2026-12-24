package zpr.mrrs.bkd.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 审核预定请求参数
 */
@Data
public class AuditRequest {

    /**
     * 审核结果，1 通过，2 驳回
     */
    @NotNull(message = "审核状态不能为空")
    private Integer status;

    /**
     * 审核意见，驳回时必填，不超过 500 位
     */
    @Size(max = 500, message = "审核意见不能超过500位")
    private String auditMsg;
}
