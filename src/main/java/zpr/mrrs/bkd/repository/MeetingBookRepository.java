package zpr.mrrs.bkd.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import zpr.mrrs.bkd.entity.MeetingBook;

import java.time.LocalDateTime;

/**
 * 预定订单数据访问接口
 */
public interface MeetingBookRepository extends JpaRepository<MeetingBook, Long> {

    /**
     * 按申请人分页查询预定
     *
     * @param userId 申请人 id
     * @param pageable 分页参数
     * @return 分页结果
     */
    Page<MeetingBook> findByUserId(Long userId, Pageable pageable);

    /**
     * 统计与指定时间段冲突的有效预定数量
     * 同一会议室下状态为待审核或审核通过，且已有记录开始时间早于新结束时间、结束时间晚于新开始时间
     *
     * @param roomId 会议室 id
     * @param startTime 新预定的开始时间
     * @param endTime 新预定的结束时间
     * @return 冲突记录数
     */
    @Query("select count(b) from MeetingBook b " +
            "where b.roomId = :roomId and b.status in (0, 1) " +
            "and b.startTime < :endTime and b.endTime > :startTime")
    long countConflicts(@Param("roomId") Long roomId,
                        @Param("startTime") LocalDateTime startTime,
                        @Param("endTime") LocalDateTime endTime);
}
