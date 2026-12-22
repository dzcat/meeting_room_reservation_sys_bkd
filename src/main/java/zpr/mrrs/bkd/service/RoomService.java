package zpr.mrrs.bkd.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import zpr.mrrs.bkd.common.BusinessException;
import zpr.mrrs.bkd.common.PageResult;
import zpr.mrrs.bkd.dto.RoomQuery;
import zpr.mrrs.bkd.dto.RoomRequest;
import zpr.mrrs.bkd.dto.RoomVO;
import zpr.mrrs.bkd.entity.MeetingRoom;
import zpr.mrrs.bkd.entity.User;
import zpr.mrrs.bkd.repository.MeetingRoomRepository;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

/**
 * 会议室相关业务
 */
@Service
@RequiredArgsConstructor
public class RoomService {

    private final MeetingRoomRepository roomRepository;

    /**
     * 分页查询会议室
     * 普通用户只能查到启用的会议室，管理员可按状态筛选
     *
     * @param query 查询条件
     * @param currentUser 当前登录用户
     * @return 分页结果
     */
    public PageResult<RoomVO> page(RoomQuery query, User currentUser) {
        int page = Math.max(query.getPage(), 1);
        int size = query.getSize() < 1 ? 10 : query.getSize();
        boolean admin = isAdmin(currentUser);

        // 全部取出再按条件过滤
        List<MeetingRoom> matched = roomRepository.findAll().stream().filter(r -> {
            if (StringUtils.hasText(query.getRoomName())
                    && !query.getRoomName().equals(r.getRoomName())) {
                return false;
            }
            if (StringUtils.hasText(query.getLocation())
                    && !query.getLocation().equals(r.getLocation())) {
                return false;
            }
            if (query.getCapacity() != null
                    && !query.getCapacity().equals(r.getCapacity())) {
                return false;
            }
            if (query.getMinCapacity() != null
                    && (r.getCapacity() == null || r.getCapacity() < query.getMinCapacity())) {
                return false;
            }
            if (StringUtils.hasText(query.getEquipment())) {
                List<String> owned = r.getEquipment() == null
                        ? List.of() : Arrays.asList(r.getEquipment().split(","));
                for (String item : query.getEquipment().split(",")) {
                    if (StringUtils.hasText(item) && !owned.contains(item.trim())) {
                        return false;
                    }
                }
            }
            if (!admin) {
                if (!Integer.valueOf(1).equals(r.getStatus())) {
                    return false;
                }
            } else if (query.getStatus() != null && !query.getStatus().equals(r.getStatus())) {
                return false;
            }
            return true;
        }).toList();

        // 手动分页
        int from = Math.min((page - 1) * size, matched.size());
        int to = Math.min(from + size, matched.size());
        List<RoomVO> list = matched.subList(from, to).stream().map(RoomVO::from).toList();
        return new PageResult<>(list, matched.size(), page, size);
    }

    /**
     * 查询会议室详情
     * 普通用户只能查看启用的会议室，停用的按不存在处理
     *
     * @param id 会议室 id
     * @param currentUser 当前登录用户
     * @return 会议室信息
     * @throws BusinessException 会议室不存在时抛出 404 业务异常
     */
    public RoomVO detail(Long id, User currentUser) {
        MeetingRoom room = roomRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "会议室不存在"));
        if (!isAdmin(currentUser) && !Integer.valueOf(1).equals(room.getStatus())) {
            throw new BusinessException(404, "会议室不存在");
        }
        return RoomVO.from(room);
    }

    /**
     * 新增或编辑会议室
     * 传 id 为编辑，不传为新增，未传的字段按空值处理
     *
     * @param request 会议室请求参数
     * @return 保存后的会议室信息
     * @throws BusinessException 编辑的会议室不存在时抛出 404 业务异常
     */
    @Transactional
    public RoomVO save(RoomRequest request) {
        LocalDateTime now = LocalDateTime.now();
        MeetingRoom room;
        if (request.getId() == null) {
            room = new MeetingRoom();
            room.setCreateTime(now);
        } else {
            room = roomRepository.findById(request.getId())
                    .orElseThrow(() -> new BusinessException(404, "会议室不存在"));
        }
        // 全量覆盖，未传的字段为 null
        room.setRoomName(request.getRoomName());
        room.setCapacity(request.getCapacity());
        room.setLocation(request.getLocation());
        room.setEquipment(request.getEquipment());
        room.setStatus(request.getStatus());
        room.setRemark(request.getRemark());
        room.setUpdateTime(now);
        return RoomVO.from(roomRepository.save(room));
    }

    /**
     * 删除会议室
     *
     * @param id 会议室 id
     * @throws BusinessException 会议室不存在时抛出 404 业务异常
     */
    @Transactional
    public void delete(Long id) {
        MeetingRoom room = roomRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "会议室不存在"));
        roomRepository.delete(room);
    }

    /**
     * 判断当前用户是否为管理员
     *
     * @param user 当前登录用户
     * @return 管理员返回 true，否则返回 false
     */
    private boolean isAdmin(User user) {
        return user.getRole() != null && user.getRole() == 1;
    }
}
