package studio;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class Access {
    private final HttpServletRequest request;
    private final StudioMapper db;

    public Access(HttpServletRequest request, StudioMapper db) {
        this.request = request;
        this.db = db;
    }

    public Long current() {
        var session = request.getSession(false);
        return session == null ? null : (Long) session.getAttribute("uid");
    }

    public long user() {
        Long id = current();
        if (id == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "请先登录");
        return id;
    }

    public long member(long filmId) {
        long id = user();
        if (!db.member(filmId, id)) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"仅限本片剧组访问");
        return id;
    }

    public long owner(long filmId) {
        long id = user();
        if (!db.owner(filmId, id)) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"仅限影片发起人操作");
        return id;
    }

    public static String optional(String value, int max) {
        String v = value == null ? "" : value.strip();
        if (v.length() > max) throw new IllegalArgumentException("内容请控制在 " + max + " 字以内");
        return v;
    }

    public static String text(String value, int max) {
        String v = optional(value, max);
        if (v.isBlank()) throw new IllegalArgumentException("请填写必填内容");
        return v;
    }
}
