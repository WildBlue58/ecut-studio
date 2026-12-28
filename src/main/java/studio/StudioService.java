package studio;

import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static studio.Access.*;

@Service
public class StudioService {
    private final StudioMapper db;
    private final Access access;
    private final BCryptPasswordEncoder passwords = new BCryptPasswordEncoder(11);

    public StudioService(StudioMapper db, Access access) {
        this.db = db;
        this.access = access;
    }

    public long authenticate(String account, String password, String name, boolean register) {
        String username = text(account,32);
        if (!username.matches("[a-zA-Z0-9_-]{3,32}")) throw new IllegalArgumentException("账号需为 3 至 32 位字母、数字、下划线或短横线");
        if (password == null || password.isBlank() || password.length() < 8 || password.getBytes(StandardCharsets.UTF_8).length > 72)
            throw new IllegalArgumentException("密码至少 8 个字符，最长 72 字节");
        if (register) db.register(username, text(name,32), passwords.encode(password));
        var row = db.account(username);
        if (row == null || (!register && !passwords.matches(password, (String) row.get("hash"))))
            throw new IllegalArgumentException("账号或密码有误");
        return ((Number)row.get("id")).longValue();
    }

    @Transactional
    public Map<String,Object> create(String title, String synopsis, String cover) {
        long userId = access.user();
        if (cover == null || !Set.of("rain","sea","night","campus").contains(cover))
            throw new IllegalArgumentException("请选一张剧照");
        var film = new HashMap<String,Object>();
        film.put("ownerId",userId);
        film.put("title",text(title,80));
        film.put("synopsis",optional(synopsis,600));
        film.put("cover",cover);
        db.create(film);
        db.join(((Number)film.get("id")).longValue(),userId);
        return film;
    }

    public void invite(long id, String username) {
        access.owner(id);
        var target = db.account(text(username,32));
        if (target == null) throw new IllegalArgumentException("没有找到这个账号");
        long uid = ((Number)target.get("id")).longValue();
        if (db.member(id,uid)) throw new IllegalArgumentException("这位同学已在组内");
        db.invite(id,uid);
    }

    @Transactional
    public void respond(long id, boolean accept) {
        long uid = access.user();
        if (db.respond(id,uid) == 0) throw new IllegalArgumentException("邀请已处理");
        if (accept) db.join(id,uid);
    }
}
