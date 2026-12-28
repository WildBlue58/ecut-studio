package studio;

import java.util.List;
import java.util.Map;

@org.apache.ibatis.annotations.Mapper
public interface StoryMapper {
    void touch(long filmId);
    List<Map<String, Object>> scenes(long filmId);
    List<Map<String, Object>> shots(long filmId);
    Map<String, Object> scene(long filmId, long sceneId);
    void addScene(long filmId, int position, String title, String script);
    int editScene(long filmId, long id, int revision, String title, String script);
    void addShot(long sceneId, int position, StoryService.Frame frame);
    int editShot(long id, int revision, long sceneId, int position, StoryService.Frame frame);
    void closeGap(long sceneId, int position);
    void moveScene(long id, int position);
    void moveShot(long id, int position);
}
