package studio;

import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class StoryController {
    private static final String STORY = "/films/{filmId}/story";
    private final StoryService service;

    public StoryController(StoryService service) {
        this.service = service;
    }

    @GetMapping(STORY)
    public StoryService.Story read(@PathVariable long filmId) {
        return service.read(filmId);
    }

    @PostMapping(STORY + "/scene")
    public List<Map<String, Object>> scene(@PathVariable long filmId, @RequestBody StoryService.Scene scene) {
        return service.saveScene(filmId, scene);
    }

    @PostMapping(STORY + "/shot")
    public List<Map<String, Object>> shot(@PathVariable long filmId, @RequestBody StoryService.Shot shot) {
        return service.saveShot(filmId, shot);
    }

    @PostMapping(STORY + "/swap")
    public List<Map<String, Object>> swap(@PathVariable long filmId, @RequestBody StoryService.Swap swap) {
        return service.swap(filmId, swap);
    }

    @PostMapping(STORY + "/suggest")
    public List<StoryService.Frame> suggest(@PathVariable long filmId, @RequestBody StoryService.Selection selection) {
        return service.suggest(filmId, selection);
    }
}
