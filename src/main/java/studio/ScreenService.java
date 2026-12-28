package studio;

import java.util.*;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static studio.Access.*;

@Service
@Transactional
public class ScreenService {
    public record Credit(String name, String duties, boolean confirmed) {}
    public record Signature(long userId, int revision) {}
    public record Draft(long cutId, String introduction, String aiNote, String frameText,
                        int atSecond, List<Signature> signatures) {}

    private final ScreenMapper db;
    private final ReviewMapper cuts;
    private final ReviewService media;
    private final Access access;

    public ScreenService(ScreenMapper db, ReviewMapper cuts, ReviewService media, Access access) {
        this.db = db;
        this.cuts = cuts;
        this.media = media;
        this.access = access;
    }

    public Map<String,Object> desk(long filmId) {
        long uid = access.member(filmId);
        var data = new HashMap<String,Object>();
        data.put("team",db.team(filmId,uid));
        data.put("approved",db.approved(filmId));
        data.put("live",db.live(filmId));
        return data;
    }

    public void sign(long filmId, Credit body) {
        long uid = access.member(filmId);
        db.credit(filmId,uid,text(body.name,32),text(body.duties,120),body.confirmed);
    }

    public long publish(long filmId, Draft input) {
        access.owner(filmId);
        if (input.signatures == null) throw new IllegalArgumentException("请检查展映内容");
        String frame = optional(input.frameText,600);
        var draft = new Draft(input.cutId,text(input.introduction,600),optional(input.aiNote,200),
                frame,frame.isEmpty() ? 0 : input.atSecond,input.signatures);
        var selected = cuts.media(filmId,draft.cutId);
        if (selected == null) throw new IllegalArgumentException("版本不属于本片");
        if (draft.atSecond < 0 || draft.atSecond * 1000L >= (int)selected.get("durationMs"))
            throw new IllegalArgumentException("请在所选版本的片长范围内标记分镜");
        media.resource((String) selected.get("fileName"));
        cuts.lockFilm(filmId);
        db.remove(filmId);
        if (db.publish(filmId,draft) != 1) throw new IllegalArgumentException("请先通过所选版本的审片");
        for (var s : draft.signatures) {
            if (s == null || db.include(filmId,s.userId,s.revision) != 1)
                throw new IllegalArgumentException("署名已变更，请刷新核对后再发布");
        }
        return db.live(filmId);
    }

    public void withdraw(long filmId) {
        access.owner(filmId);
        cuts.lockFilm(filmId);
        db.remove(filmId);
    }

    private ResponseStatusException hidden() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "影片尚未展映或已撤下");
    }

    public List<Map<String,Object>> catalog() {
        return db.catalog(null,null);
    }

    public Map<String,Object> detail(long id) {
        var films = db.catalog(id,null);
        if (films.isEmpty()) throw hidden();
        var film = films.get(0);
        film.put("credits",db.billing(id));
        return film;
    }

    public Map<String,Object> portfolio(long userId) {
        return Map.of("films",db.catalog(null,userId),"jobs",db.recruiting(userId));
    }

    public Resource stream(long id, String part) {
        var row = db.file(id);
        if (row == null || row.get(part) == null) throw hidden();
        return media.resource((String)row.get(part));
    }
}
