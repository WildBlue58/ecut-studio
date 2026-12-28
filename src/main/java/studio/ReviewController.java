package studio;

import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import studio.ReviewService.Review;

@RestController
@RequestMapping("/api")
public class ReviewController {
    private static final String CUTS = "/films/{filmId}/cuts";
    private static final String CUT = CUTS + "/{cutId}";
    private final ReviewService service;

    public ReviewController(ReviewService service) {
        this.service = service;
    }

    @GetMapping(CUTS)
    public Review list(@PathVariable long filmId) {
        return service.list(filmId);
    }

    @PostMapping(value = CUTS, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Review upload(@PathVariable long filmId, @RequestParam MultipartFile video,
                         @RequestParam(required = false) MultipartFile caption) {
        return service.upload(filmId, video, caption);
    }

    public record Note(Integer timeMs, String content) {}
    public record Status(Boolean resolved) {}

    @PostMapping(CUT + "/notes")
    public Review comment(@PathVariable long filmId, @PathVariable long cutId, @RequestBody Note note) {
        return service.comment(filmId, cutId, note.timeMs(), note.content());
    }

    @PostMapping(CUT + "/notes/{noteId}")
    public Review resolve(@PathVariable long filmId, @PathVariable long cutId, @PathVariable long noteId,
                          @RequestBody Status status) {
        return service.resolve(filmId, cutId, noteId, status.resolved());
    }

    @PostMapping(CUT + "/approve")
    public Review approve(@PathVariable long filmId, @PathVariable long cutId) {
        return service.approve(filmId, cutId);
    }

    @GetMapping(CUT + "/video")
    public ResponseEntity<Resource> video(@PathVariable long filmId, @PathVariable long cutId) {
        return stream(service.media(filmId, cutId, false), "video/mp4");
    }

    @GetMapping(CUT + "/caption")
    public ResponseEntity<Resource> caption(@PathVariable long filmId, @PathVariable long cutId) {
        return stream(service.media(filmId, cutId, true), "text/vtt;charset=UTF-8");
    }

    // 返回完整 Resource，由 Spring MVC 根据 Range 请求头处理分段读取。
    static ResponseEntity<Resource> stream(Resource file, String type) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .header("Content-Security-Policy", "default-src 'none'; sandbox")
                .contentType(MediaType.parseMediaType(type)).body(file);
    }
}
