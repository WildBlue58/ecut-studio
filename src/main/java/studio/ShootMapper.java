package studio;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ShootMapper {
    void touch(long filmId);
    Map<String, Object> nextCall(long userId);
    List<Map<String, Object>> calls(long filmId);
    List<Map<String, Object>> attendees(long filmId);
    List<Map<String, Object>> members(long filmId);
    List<Map<String, Object>> shots(long filmId);
    List<Map<String, Object>> takes(long filmId);

    void insertCall(long filmId, ShootService.Call call);
    int updateCall(long filmId, ShootService.Call call);
    void removeAbsent(long callId, List<Long> userIds);
    void addAttendees(long callId, List<Long> userIds);
    Integer lockSchedule(long filmId, long callId, long userId);
    void confirm(long callId, long userId, int version);

    Long lockShot(long filmId, long shotId);
    Integer lastTake(long shotId);
    void insertTake(long shotId, int takeNo, String note);
    void choose(long shotId, int takeNo);
}
