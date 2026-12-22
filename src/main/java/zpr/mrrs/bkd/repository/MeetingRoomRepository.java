package zpr.mrrs.bkd.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import zpr.mrrs.bkd.entity.MeetingRoom;

/**
 * 会议室数据访问接口
 */
public interface MeetingRoomRepository extends JpaRepository<MeetingRoom, Long> {
}
