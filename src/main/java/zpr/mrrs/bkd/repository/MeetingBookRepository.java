package zpr.mrrs.bkd.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import zpr.mrrs.bkd.entity.MeetingBook;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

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

    /**
     * 统计与指定时间段冲突的其他有效预定数量，排除指定预定自身
     *
     * @param roomId 会议室 id
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param excludeId 需要排除的预定 id
     * @return 冲突记录数
     */
    @Query("select count(b) from MeetingBook b " +
            "where b.roomId = :roomId and b.status in (0, 1) " +
            "and b.startTime < :endTime and b.endTime > :startTime " +
            "and b.id <> :excludeId")
    long countConflictsExcluding(@Param("roomId") Long roomId,
                                 @Param("startTime") LocalDateTime startTime,
                                 @Param("endTime") LocalDateTime endTime,
                                 @Param("excludeId") Long excludeId);

    /**
     * 将已结束的审核通过预定批量更新为已完成
     *
     * @param now 当前时间
     * @return 更新的记录数
     */
    @Modifying
    @Query("update MeetingBook b set b.status = 4, b.updateTime = :now " +
            "where b.status = 1 and b.endTime <= :now")
    int completeFinished(@Param("now") LocalDateTime now);

    /**
     * 将已结束的待审核预定批量更新为已取消
     *
     * @param now 当前时间
     * @return 更新的记录数
     */
    @Modifying
    @Query("update MeetingBook b set b.status = 3, b.updateTime = :now " +
            "where b.status = 0 and b.endTime <= :now")
    int cancelExpiredPending(@Param("now") LocalDateTime now);

    /**
     * 查询与指定时间范围有交集且需要展示的预定
     * 只查待审核、审核通过、已完成三种状态，按开始时间升序排列
     *
     * @param startTime 查询开始时间
     * @param endTime 查询结束时间
     * @return 预定列表
     */
    @Query("select b from MeetingBook b " +
            "where b.status in (0, 1, 4) " +
            "and b.startTime < :endTime and b.endTime > :startTime " +
            "order by b.startTime asc, b.id asc")
    List<MeetingBook> findSchedule(@Param("startTime") LocalDateTime startTime,
                                   @Param("endTime") LocalDateTime endTime);

    /**
     * 按 id 查询预定并加行锁
     * 用于审核时防止两个管理员同时处理同一条预定
     *
     * @param id 预定 id
     * @return 预定
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from MeetingBook b where b.id = :id")
    Optional<MeetingBook> findByIdForUpdate(@Param("id") Long id);
}
