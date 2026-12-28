package studio;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ShootService {
    private final ShootMapper mapper;
    private final Access access;

    public ShootService(ShootMapper mapper, Access access) {
        this.mapper = mapper;
        this.access = access;
    }

    public static class Call {
        public Long id;
        public int revision;
        public String title;
        public String startAt;
        public String location;
        public String sceneInfo;
        public String note;
        public List<Long> userIds;
    }

    public Map<String, Object> nextCall() {
        var call = mapper.nextCall(access.user());
        return call == null ? Map.of() : call;
    }

    public Map<String, Object> board(long filmId) {
        access.member(filmId);
        return Map.of("calls", mapper.calls(filmId), "attendees", mapper.attendees(filmId),
                "members", mapper.members(filmId), "shots", mapper.shots(filmId), "takes", mapper.takes(filmId));
    }

    public long save(long filmId, Call call) {
        access.owner(filmId);
        call.title = Access.text(call.title, 80);
        call.location = Access.text(call.location, 160);
        call.sceneInfo = Access.text(call.sceneInfo, 200);
        call.note = Access.optional(call.note, 500);
        call.startAt = Access.text(call.startAt, 16);
        try {
            if (LocalDateTime.parse(call.startAt).getYear() < 1000) {
                throw new IllegalArgumentException("请填写有效的集合年份");
            }
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("请填写有效的集合日期和时间");
        }

        var members = mapper.members(filmId).stream()
                .map(m -> ((Number) m.get("id")).longValue()).collect(Collectors.toSet());
        if (call.userIds == null || call.userIds.isEmpty() || !members.containsAll(call.userIds)) {
            throw new IllegalArgumentException("请从当前剧组中选择到场人员");
        }

        if (call.id == null) {
            mapper.insertCall(filmId, call);
        } else {
            if (mapper.updateCall(filmId, call) != 1) {
                throw new IllegalArgumentException("通告不存在或已修改，请刷新后再试");
            }
            mapper.removeAbsent(call.id, call.userIds);
        }
        mapper.addAttendees(call.id, call.userIds);
        mapper.touch(filmId);
        return call.id;
    }

    public void confirm(long filmId, long callId, int version) {
        long userId = access.member(filmId);
        Integer latest = mapper.lockSchedule(filmId, callId, userId);
        if (latest == null || latest != version) {
            throw new IllegalArgumentException("到场安排已变更，请刷新后查看最新通告");
        }
        mapper.confirm(callId, userId, version);
    }

    // 同一镜头的记条和选用串行处理，避免多人同时记下相同条号。
    private int lockAndCount(long filmId, long shotId) {
        access.member(filmId);
        if (mapper.lockShot(filmId, shotId) == null) {
            throw new IllegalArgumentException("影片中找不到该镜头");
        }
        Integer last = mapper.lastTake(shotId);
        return last == null ? 0 : last;
    }

    public int recordTake(long filmId, long shotId, String note, boolean chosen) {
        int takeNo = lockAndCount(filmId, shotId) + 1;
        mapper.insertTake(shotId, takeNo, Access.optional(note, 300));
        if (chosen) {
            mapper.choose(shotId, takeNo);
        }
        mapper.touch(filmId);
        return takeNo;
    }

    public void choose(long filmId, long shotId, Integer takeNo) {
        int last = lockAndCount(filmId, shotId);
        if (takeNo == null || last == 0 || takeNo < 0 || takeNo > last) {
            throw new IllegalArgumentException("请选择本镜已经拍摄的条次");
        }
        mapper.choose(shotId, takeNo);
        mapper.touch(filmId);
    }
}
