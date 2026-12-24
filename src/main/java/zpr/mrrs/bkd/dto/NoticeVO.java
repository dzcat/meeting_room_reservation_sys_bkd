package zpr.mrrs.bkd.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import zpr.mrrs.bkd.entity.Notice;

import java.time.LocalDateTime;

/**
 * 返回给前端的公告信息
 */
@Data
public class NoticeVO {

    /**
     * 主键
     */
    private Long id;

    /**
     * 标题
     */
    private String title;

    /**
     * 内容
     */
    private String content;

    /**
     * 发布人 id
     */
    private Long userId;

    /**
     * 发布人姓名，取真实姓名，真实姓名为空时取登录名
     */
    private String publisherName;

    /**
     * 状态，0 已下架，1 已发布
     */
    private Integer status;

    /**
     * 发布时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime publishTime;

    /**
     * 更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;

    /**
     * 由公告实体转换成返回对象
     *
     * @param notice 公告实体
     * @param publisherName 发布人姓名
     * @return 公告信息对象
     */
    public static NoticeVO from(Notice notice, String publisherName) {
        NoticeVO vo = new NoticeVO();
        vo.setId(notice.getId());
        vo.setTitle(notice.getTitle());
        vo.setContent(notice.getContent());
        vo.setUserId(notice.getUserId());
        vo.setPublisherName(publisherName);
        vo.setStatus(notice.getStatus());
        vo.setPublishTime(notice.getPublishTime());
        vo.setUpdateTime(notice.getUpdateTime());
        return vo;
    }
}
