package com.minefield.adventure;

import com.google.gson.Gson;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import com.minefield.engine.Board.State;

/** Tuyến phát hành xếp theo số màn chính thức. Mỗi chương có sáu màn liên tiếp. */
public final class Campaign {
    private record Link(int slot, String key) {}
    public record Stage(int slot, AdventureLevel level) {}
    public record Chapter(int id,String nameVi,String nameEn,String description,String theme) {}
    public record Progress(Stage stage, boolean unlocked, int attempts, int wins, int stars,
            Long bestMs, Integer bestMoves, String firstWin, String savedSession,Chapter chapter) {}
    /** Biên nhận bất biến cho một UUID thắng, dùng cả khi ghi lại snapshot cùng revision mới. */
    public record Completion(String sessionId, int slot, AdventureEngine.Result result, int stars, int gainedStars,
            boolean firstWin, boolean chapterCompleted, boolean campaignCompleted, Long previousMs,
            Integer previousMoves, long bestMs, int bestMoves, String nextKey) {}
    private Campaign() {}
    private static final class Bundled {
        static final List<Stage> ROUTE=loadRoute();
    }

    public static List<Stage> route() {
        return Bundled.ROUTE;
    }

    private static List<Stage> loadRoute() {
        var levels=new HashMap<String,AdventureLevel>();
        AdventureLevel.catalog().forEach(l->levels.put(l.id(),l));
        try(var stream=Objects.requireNonNull(Campaign.class.getResourceAsStream("/adventure/campaign.json"));
                var reader=new InputStreamReader(stream,StandardCharsets.UTF_8)) {
            var stages=new ArrayList<Stage>();
            int previous=0;
            for(var entry:new Gson().fromJson(reader,Link[].class)) {
                var level=levels.remove(entry.key());
                if(level==null || entry.slot()!=previous+1 || entry.slot()>30 || (entry.slot()-1)/6+1!=level.world())
                    throw new IllegalArgumentException("Invalid campaign slot "+entry.slot());
                stages.add(new Stage(entry.slot(),level)); previous=entry.slot();
            }
            if(stages.size()!=30 || !levels.isEmpty())
                throw new IllegalArgumentException("Incomplete campaign manifest");
            return List.copyOf(stages);
        } catch(IOException ex) {throw new UncheckedIOException(ex);}
    }
    /** Sao thứ ba yêu cầu đồng thời đủ điều kiện của sao thứ hai. */
    public static int stars(AdventureLevel level, AdventureEngine.Result result) {
        if(result.state()!=State.WON) return 0;
        if(!result.optional().containsAll(level.optional().keySet())) return 1;
        return result.starCriteria().containsAll(level.stars().keySet()) ? 3 : 2;
    }
}
