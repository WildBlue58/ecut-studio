package studio;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class StudioController {
    private final StudioMapper db;
    private final StudioService service;
    private final Access access;

    public StudioController(StudioMapper db, StudioService service, Access access) {
        this.db = db;
        this.service = service;
        this.access = access;
    }

    record Credentials(String username, String password, String name) {}
    record Profile(String name, String bio) {}
    record Film(String title, String synopsis, String cover) {}
    record Invite(String username) {}
    record Answer(boolean accept) {}

    @GetMapping("/me")
    public Map<String,Object> me() {
        return access.current() == null ? null : db.user(access.user());
    }

    @PostMapping("/{action:login|register}")
    public Map<String,Object> login(@PathVariable String action, @RequestBody Credentials body, HttpServletRequest request) {
        long id = service.authenticate(body.username(),body.password(),body.name(),action.equals("register"));
        if (request.getSession(false) != null) request.getSession().invalidate();
        request.getSession().setAttribute("uid", id);
        return db.user(id);
    }

    @PostMapping("/logout")
    public void logout(HttpServletRequest req) {
        if (req.getSession(false) != null) req.getSession().invalidate();
    }

    @PostMapping("/profile")
    public Map<String,Object> profile(@RequestBody Profile profile) {
        db.profile(access.user(),Access.text(profile.name(),32),Access.optional(profile.bio(),300));
        return me();
    }

    @GetMapping("/films")
    public Map<String,Object> list() {
        long uid = access.user();
        return Map.of("films", db.films(uid), "invitations", db.invitations(uid));
    }

    @GetMapping("/films/{id}")
    public Map<String,Object> film(@PathVariable long id) {
        access.member(id);
        return db.film(id);
    }

    @PostMapping("/films")
    public Map<String,Object> create(@RequestBody Film body) {
        return service.create(body.title(),body.synopsis(),body.cover());
    }

    @PostMapping("/films/{id}/invite")
    public void invite(@PathVariable long id,@RequestBody Invite body) {
        service.invite(id,body.username());
    }

    @PostMapping("/invitations/{id}")
    public void answer(@PathVariable long id,@RequestBody Answer body) {
        service.respond(id,body.accept());
    }
}
