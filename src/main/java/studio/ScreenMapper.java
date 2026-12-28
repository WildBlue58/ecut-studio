package studio;

import java.util.*;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ScreenMapper {
    void credit(long filmId, long userId, String name, String duties, boolean confirmed);
    List<Map<String,Object>> team(long filmId, long userId);
    List<Map<String,Object>> approved(long filmId);
    Long live(long filmId);
    void remove(long filmId);
    int publish(long filmId, ScreenService.Draft draft);
    int include(long filmId, long userId, int revision);
    List<Map<String,Object>> catalog(Long id, Long userId);
    List<Map<String,Object>> billing(long id);
    List<Map<String,Object>> recruiting(long userId);
    Map<String,Object> file(long id);
}
