package studio;

import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class ShootController {
    private final ShootService service;

    public ShootController(ShootService service) {
        this.service = service;
    }

    public record Confirmation(int version) {}
    public record Take(String note, boolean chosen) {}
    public record Choice(Integer takeNo) {}

    @GetMapping("/next-call")
    public Map<String, Object> nextCall() {
        return service.nextCall();
    }

    @GetMapping("/films/{filmId}/shoot")
    public Map<String, Object> board(@PathVariable long filmId) {
        return service.board(filmId);
    }

    @PostMapping("/films/{filmId}/shoot/calls")
    public Map<String, Long> save(@PathVariable long filmId, @RequestBody ShootService.Call call) {
        return Map.of("id", service.save(filmId, call));
    }

    @PostMapping("/films/{filmId}/shoot/calls/{callId}/confirm")
    public Map<String, Boolean> confirm(@PathVariable long filmId, @PathVariable long callId,
                                        @RequestBody Confirmation body) {
        service.confirm(filmId, callId, body.version());
        return Map.of("ok", true);
    }

    @PostMapping("/films/{filmId}/shoot/shots/{shotId}/takes")
    public Map<String, Integer> recordTake(@PathVariable long filmId, @PathVariable long shotId,
                                          @RequestBody Take body) {
        return Map.of("takeNo", service.recordTake(filmId, shotId, body.note(), body.chosen()));
    }

    @PostMapping("/films/{filmId}/shoot/shots/{shotId}/choice")
    public Map<String, Boolean> choose(@PathVariable long filmId, @PathVariable long shotId,
                                       @RequestBody Choice body) {
        service.choose(filmId, shotId, body.takeNo());
        return Map.of("ok", true);
    }
}
