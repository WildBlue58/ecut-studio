package studio;

import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StoryService {
    public record Story(List<Map<String, Object>> scenes, List<Map<String, Object>> shots, String aiDestination) {}
    public record Scene(Long id, int revision, String title, String script) {}
    public record Frame(String description, String framing, String sound, int seconds, String still) {
        Frame checked() {
            if (seconds < 1 || seconds > 3600) throw new IllegalArgumentException("预计片长应为 1 到 3600 秒");
            if (still != null && !still.isBlank() && !List.of("night","sea","rain","campus").contains(still))
                throw new IllegalArgumentException("请从片场选择参考图");
            return new Frame(Access.text(description, 600), Access.optional(framing, 32),
                    Access.optional(sound, 200), seconds, Access.optional(still,40));
        }
    }
    public record Shot(Long id, int revision, long sceneId, Frame frame, Integer sourceRevision) {}
    public record Swap(Long sceneId, long first, long second) {}
    public record Selection(long sceneId, int revision, String excerpt, String destination, boolean confirmed) {}

    private final Access access;
    private final StoryMapper mapper;
    private final StoryAi ai;

    public StoryService(Access access, StoryMapper mapper, StoryAi ai) {
        this.access = access;
        this.mapper = mapper;
        this.ai = ai;
    }

    @Transactional(readOnly = true)
    public Story read(long filmId) {
        access.member(filmId);
        return new Story(mapper.scenes(filmId), mapper.shots(filmId), ai.destination());
    }

    private void beginEdit(long filmId) {
        access.member(filmId);
        // 同一影片先锁影片行，再读取最新顺序，避免同时追加或调序时出现重复镜号。
        mapper.touch(filmId);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public List<Map<String, Object>> saveScene(long filmId, Scene scene) {
        beginEdit(filmId);
        String title = Access.text(scene.title, 80);
        String script = Access.optional(scene.script, 15000);
        if (scene.id == null) {
            mapper.addScene(filmId, mapper.scenes(filmId).size() + 1, title, script);
        } else if (mapper.editScene(filmId, scene.id, scene.revision, title, script) != 1) {
            throw new IllegalArgumentException("场次已变更，请保留输入并刷新核对");
        }
        return mapper.scenes(filmId);
    }

    private Map<String, Object> checkScene(long filmId, long sceneId, Integer revision) {
        var scene = mapper.scene(filmId, sceneId);
        if (scene == null) throw new IllegalArgumentException("找不到该场次");
        if (revision != null && !revision.equals(scene.get("revision"))) {
            throw new IllegalArgumentException("剧本原文已变更，请核对最新版本后重新选段");
        }
        return scene;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public List<Map<String, Object>> saveShot(long filmId, Shot shot) {
        beginEdit(filmId);
        checkScene(filmId, shot.sceneId, shot.sourceRevision);
        if (shot.frame == null) throw new IllegalArgumentException("请填写镜头内容");
        Frame frame = shot.frame.checked();
        var shots = mapper.shots(filmId);
        int end = 1;
        for (var row : shots) {
            if (row.get("sceneId").equals(shot.sceneId)) end++;
        }
        if (shot.id == null) {
            mapper.addShot(shot.sceneId, end, frame);
        } else {
            var old = shots.stream().filter(row -> shot.id.equals(row.get("id"))).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("找不到该镜头"));
            long from = (long) old.get("sceneId");
            int position = (int) old.get("position");
            if (mapper.editShot(shot.id, shot.revision, shot.sceneId, from == shot.sceneId ? position : end, frame) != 1) {
                throw new IllegalArgumentException("镜头已变更，请保留输入并刷新核对");
            }
            if (from != shot.sceneId) mapper.closeGap(from, position);
        }
        return mapper.shots(filmId);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public List<Map<String, Object>> swap(long filmId, Swap swap) {
        beginEdit(filmId);
        var rows = swap.sceneId == null ? mapper.scenes(filmId) : mapper.shots(filmId);
        int first = 0, second = 0;
        for (var row : rows) {
            if (swap.sceneId != null && !swap.sceneId.equals(row.get("sceneId"))) continue;
            if (row.get("id").equals(swap.first)) first = (int) row.get("position");
            if (row.get("id").equals(swap.second)) second = (int) row.get("position");
        }
        if (first == 0 || second != first + 1) throw new IllegalArgumentException("顺序已变更，请刷新后重试");
        if (swap.sceneId == null) {
            mapper.moveScene(swap.first, second);
            mapper.moveScene(swap.second, first);
            return mapper.scenes(filmId);
        }
        mapper.moveShot(swap.first, second);
        mapper.moveShot(swap.second, first);
        return mapper.shots(filmId);
    }

    // 请求期间不占用数据库连接，返回时用新会话复查成员资格和原文版本。
    public List<Frame> suggest(long filmId, Selection selection) {
        access.member(filmId);
        if (ai.destination() == null) throw new IllegalArgumentException("未配置 AI 服务，可继续手工建镜");
        if (!selection.confirmed || !ai.destination().equals(selection.destination)) {
            throw new IllegalArgumentException("请先确认选段和接收服务");
        }
        var scene = checkScene(filmId, selection.sceneId, selection.revision);
        String excerpt = selection.excerpt;
        if (excerpt == null || excerpt.isBlank() || excerpt.length() > 2000
                || !((String) scene.get("script")).contains(excerpt)) {
            throw new IllegalArgumentException("请从已保存的剧本中选择 1 到 2000 字");
        }
        var suggestions = ai.suggest(excerpt);
        access.member(filmId);
        checkScene(filmId, selection.sceneId, selection.revision);
        return suggestions;
    }
}
