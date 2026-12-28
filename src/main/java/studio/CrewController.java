package studio;

import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class CrewController {
    public record Job(String filmTitle, String roleName, int capacity, String campus,
                      String weekday, String startTime, String endTime, String equipment,
                      String description, String cover) {}
    public record Application(String availability, String note) {}
    public record Decision(String status) {}

    private final CrewService service;

    public CrewController(CrewService service) {
        this.service = service;
    }

    @GetMapping("/jobs")
    public List<Map<String, Object>> jobs() {
        return service.jobs();
    }

    @GetMapping("/jobs/mine")
    public List<Map<String, Object>> mine() {
        return service.mine();
    }

    @GetMapping("/films/{filmId}/crew")
    public Map<String, Object> crew(@PathVariable long filmId) {
        return service.crew(filmId);
    }

    @PostMapping("/films/{filmId}/jobs")
    public boolean publish(@PathVariable long filmId, @RequestBody Job job) {
        service.publish(filmId, job);
        return true;
    }

    @PostMapping("/jobs/{jobId}/apply")
    public boolean apply(@PathVariable long jobId, @RequestBody Application application) {
        service.apply(jobId, application);
        return true;
    }

    @PostMapping("/jobs/{jobId}/applications/{applicationId}")
    public boolean decide(@PathVariable long jobId, @PathVariable long applicationId, @RequestBody Decision decision) {
        service.decide(jobId, applicationId, decision.status());
        return true;
    }
}
