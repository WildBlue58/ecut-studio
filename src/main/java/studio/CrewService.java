package studio;

import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import studio.CrewController.Job;

@Service
@Transactional
public class CrewService {
    private final Access access;
    private final CrewMapper mapper;

    public CrewService(Access access, CrewMapper mapper) {
        this.access = access;
        this.mapper = mapper;
    }

    public List<Map<String, Object>> jobs() {
        return mapper.openJobs(access.current());
    }

    public List<Map<String, Object>> mine() {
        return mapper.myApplications(access.user());
    }

    public Map<String, Object> crew(long filmId) {
        long userId = access.member(filmId);
        return Map.of("members", mapper.members(filmId), "jobs", mapper.filmJobs(filmId),
                "pending", mapper.ownerId(filmId) == userId ? mapper.pending(filmId) : List.of());
    }

    public void publish(long filmId, Job job) {
        access.owner(filmId);
        if (job.capacity() < 1 || job.capacity() > 99) {
            throw new IllegalArgumentException("招募人数请填写 1 至 99 的整数");
        }
        String day = Access.text(job.weekday(), 2);
        String start = Access.text(job.startTime(), 5);
        String end = Access.text(job.endTime(), 5);
        String time = "([01][0-9]|2[0-3]):[0-5][0-9]";
        if (!day.matches("周[一二三四五六日]") || !start.matches(time) || !end.matches(time)
                || start.compareTo(end) >= 0) {
            throw new IllegalArgumentException("请填写同一天内的有效起止时段");
        }
        String cover = Access.optional(job.cover(), 40);
        if (!cover.isEmpty() && !List.of("rain", "sea", "night", "campus").contains(cover)) {
            throw new IllegalArgumentException("请选择片库中的剧照或无图");
        }
        Job snapshot = new Job(Access.text(job.filmTitle(), 80), Access.text(job.roleName(), 32),
                job.capacity(), Access.text(job.campus(), 40), day, start, end,
                Access.text(job.equipment(), 160), Access.text(job.description(), 600), cover);
        if (mapper.publish(filmId, snapshot) != 1) {
            throw new IllegalArgumentException("片名已变更，请刷新后重新预览");
        }
    }

    private Map<String, Object> lockJob(long jobId) {
        var job = mapper.lockJob(jobId);
        if (job == null) {
            throw new IllegalArgumentException("找不到这个岗位");
        }
        return job;
    }

    public void apply(long jobId, CrewController.Application application) {
        long userId = access.user();
        var job = lockJob(jobId);
        if (mapper.ownerId((long) job.get("filmId")) == userId) {
            throw new IllegalArgumentException("发起人无需申请自己的岗位");
        }
        if (((Number) job.get("remaining")).intValue() <= 0) {
            throw new IllegalArgumentException("这个岗位已招满");
        }
        mapper.apply(jobId, userId, Access.text(application.availability(), 120),
                Access.optional(application.note(), 300));
    }

    public void decide(long jobId, long applicationId, String status) {
        var job = lockJob(jobId);
        long filmId = (long) job.get("filmId");
        access.owner(filmId);
        if (!"accepted".equals(status) && !"rejected".equals(status)) {
            throw new IllegalArgumentException("请选择录用或婉拒");
        }
        int remaining = ((Number) job.get("remaining")).intValue();
        if (remaining <= 0 || mapper.decide(jobId, applicationId, status) != 1) {
            throw new IllegalArgumentException("申请已处理或不属于该岗位，请刷新");
        }
        if ("accepted".equals(status)) {
            mapper.joinCrew(filmId, applicationId);
            mapper.hire(jobId);
            if (remaining == 1) {
                mapper.markFilled(jobId);
            }
        }
    }
}
