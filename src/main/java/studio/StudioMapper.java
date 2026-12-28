package studio;

import org.apache.ibatis.annotations.Mapper;
import java.util.*;

@Mapper
public interface StudioMapper {
    Map<String,Object> user(long id);
    Map<String,Object> account(String username);
    void register(String username, String name, String hash);
    void profile(long id, String name, String bio);
    boolean member(long filmId, long userId);
    boolean owner(long filmId, long userId);
    List<Map<String,Object>> films(long userId);
    Map<String,Object> film(long filmId);
    void create(Map<String,Object> film);
    void join(long filmId, long userId);
    void invite(long filmId, long userId);
    List<Map<String,Object>> invitations(long userId);
    int respond(long filmId, long userId);
}
