package zpr.mrrs.bkd.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新增或编辑公告请求参数
 * 传 id 时为编辑，不传 id 时为新增
 */
@Data
public class NoticeRequest {

    /**
     * 公告 id，编辑时传，新增时不传
     */
    private Long id;

    /**
     * 标题，必填，不超过 100 位
     */
    @NotBlank(message = "公告标题不能为空")
    @Size(max = 100, message = "公告标题不能超过100位")
    private String title;

    /**
     * 内容，必填，TEXT 类型不限长度
     */
    @NotBlank(message = "公告内容不能为空")
    private String content;

    /**
     * 状态，0 已下架，1 已发布，不传默认 1
     */
    private Integer status;
}
