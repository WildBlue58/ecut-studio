package studio;

import java.util.List;
import java.util.Map;

@org.apache.ibatis.annotations.Mapper
public interface ReviewMapper {
    List<Map<String, Object>> cuts(long filmId);
    List<Map<String, Object>> notes(long filmId);
    Map<String, Object> media(long filmId, long cutId);

    Long lockFilm(long filmId);
    void insertCut(long filmId, long userId, String fileName, String captionName, int durationMs);
    void insertNote(long cutId, long userId, int timeMs, String content);
    int resolve(long filmId, long cutId, long noteId, boolean resolved);
    int approve(long filmId, long cutId);
}
