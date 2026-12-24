package zpr.mrrs.bkd.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import zpr.mrrs.bkd.entity.Notice;

/**
 * 公告数据访问接口
 */
public interface NoticeRepository extends JpaRepository<Notice, Long> {

    /**
     * 按状态分页查询公告
     *
     * @param status 状态，0 已下架，1 已发布
     * @param pageable 分页与排序参数
     * @return 分页结果
     */
    Page<Notice> findByStatus(Integer status, Pageable pageable);
}
