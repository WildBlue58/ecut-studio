package studio;

import java.util.*;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class ScreenController {
    private final ScreenService service;
    public ScreenController(ScreenService service) { this.service = service; }

    @GetMapping("/films/{id}/screen")
    public Map<String,Object> desk(@PathVariable long id) { return service.desk(id); }

    @PostMapping("/films/{id}/credit")
    public void credit(@PathVariable long id,@RequestBody ScreenService.Credit credit) { service.sign(id,credit); }

    @PostMapping("/films/{id}/publish")
    public long publish(@PathVariable long id,@RequestBody ScreenService.Draft draft) {
        return service.publish(id,draft);
    }

    @PostMapping("/films/{id}/withdraw")
    public void withdraw(@PathVariable long id) { service.withdraw(id); }

    @GetMapping("/shows")
    public List<Map<String,Object>> catalog() { return service.catalog(); }

    @GetMapping("/shows/{id}")
    public Map<String,Object> detail(@PathVariable long id) { return service.detail(id); }

    @GetMapping("/authors/{id}")
    public Map<String,Object> portfolio(@PathVariable long id) { return service.portfolio(id); }

    @GetMapping("/shows/{id}/{part:caption|video}")
    public ResponseEntity<Resource> stream(@PathVariable long id,@PathVariable String part) {
        return ReviewController.stream(service.stream(id,part),part.equals("video") ? "video/mp4" : "text/vtt;charset=UTF-8");
    }
}
