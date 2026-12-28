package studio;

import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@Transactional
public class ReviewService {
    public record Review(List<Map<String, Object>> cuts, List<Map<String, Object>> notes) {}

    private final ReviewMapper mapper;
    private final Access access;
    private final Path directory = Path.of(System.getenv().getOrDefault("MEDIA_DIR", "./media")).toAbsolutePath().normalize();

    public ReviewService(ReviewMapper mapper, Access access) {
        this.mapper = mapper;
        this.access = access;
    }

    public Review list(long filmId) {
        access.member(filmId);
        return snapshot(filmId);
    }

    private Review snapshot(long filmId) {
        return new Review(mapper.cuts(filmId), mapper.notes(filmId));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Review upload(long filmId, MultipartFile video, MultipartFile caption) {
        long userId = access.member(filmId);
        var upload = ReviewMedia.save(directory, video, false);
        String captionName = caption == null ? null : ReviewMedia.save(directory, caption, true).filename();
        // 同一影片串行分配版本号，文件写完再取锁。
        if (mapper.lockFilm(filmId) == null) throw new IllegalArgumentException("影片不存在");
        mapper.insertCut(filmId, userId, upload.filename(), captionName, upload.durationMs());
        return snapshot(filmId);
    }

    public Review comment(long filmId, long cutId, Integer timeMs, String content) {
        long userId = access.member(filmId);
        var cut = requireCut(filmId, cutId);
        if (timeMs == null || timeMs < 0 || timeMs >= (int)cut.get("durationMs")) throw new IllegalArgumentException("请选择有效的审片时间点");
        mapper.insertNote(cutId, userId, timeMs, Access.text(content, 600));
        return snapshot(filmId);
    }

    public Review resolve(long filmId, long cutId, long noteId, Boolean resolved) {
        access.member(filmId);
        if (resolved == null) throw new IllegalArgumentException("请选择意见状态");
        if (mapper.resolve(filmId, cutId, noteId, resolved) == 0) {
            throw new IllegalArgumentException("未找到该版本的审片意见，请刷新");
        }
        return snapshot(filmId);
    }

    public Review approve(long filmId, long cutId) {
        access.owner(filmId);
        if (mapper.approve(filmId, cutId) == 0) throw new IllegalArgumentException("未找到待确认的剪辑版本，请刷新");
        return snapshot(filmId);
    }

    private Map<String, Object> requireCut(long filmId, long cutId) {
        var cut = mapper.media(filmId, cutId);
        if (cut == null) throw new IllegalArgumentException("剪辑版本不存在");
        return cut;
    }

    public Resource media(long filmId, long cutId, boolean caption) {
        access.member(filmId);
        var cut = requireCut(filmId, cutId);
        return resource((String) cut.get(caption ? "captionName" : "fileName"));
    }

    // 调用方先核对组内身份或展映状态，只传数据库中的文件名。
    public Resource resource(String filename) {
        if (filename == null || !filename.matches("[A-Za-z0-9_-][A-Za-z0-9_.-]*\\.(mp4|vtt)")) {
            throw new IllegalArgumentException("媒体文件名无效");
        }
        Path path = (filename.startsWith("demo-") ? Path.of("samples") : directory).resolve(filename);
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS) || !Files.isReadable(path)) {
            throw new IllegalArgumentException("媒体文件不存在或无法读取");
        }
        return new FileSystemResource(path);
    }
}
