package zpr.mrrs.bkd.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import zpr.mrrs.bkd.entity.MeetingRoom;

import java.util.Optional;

/**
 * 会议室数据访问接口
 */
public interface MeetingRoomRepository extends JpaRepository<MeetingRoom, Long> {

    /**
     * 按 id 查询会议室并加行锁
     * 用于提交预定和审核通过时串行化同一会议室的冲突校验
     *
     * @param id 会议室 id
     * @return 会议室
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from MeetingRoom r where r.id = :id")
    Optional<MeetingRoom> findByIdForUpdate(@Param("id") Long id);
}
