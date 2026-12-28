package studio;

import java.util.List;
import java.util.Map;

@org.apache.ibatis.annotations.Mapper
public interface CrewMapper {
    List<Map<String, Object>> openJobs(Long viewerId);
    List<Map<String, Object>> myApplications(long userId);
    List<Map<String, Object>> members(long filmId);
    List<Map<String, Object>> filmJobs(long filmId);
    List<Map<String, Object>> pending(long filmId);
    long ownerId(long filmId);
    int publish(long filmId, CrewController.Job job);
    Map<String, Object> lockJob(long jobId);
    void apply(long jobId, long userId, String availability, String note);
    int decide(long jobId, long applicationId, String status);
    void joinCrew(long filmId, long applicationId);
    void hire(long jobId);
    void markFilled(long jobId);
}
