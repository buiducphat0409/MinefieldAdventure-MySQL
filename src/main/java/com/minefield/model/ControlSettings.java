package com.minefield.model;

import java.util.Set;

/** Tùy chọn theo chủ tài khoản, tách khỏi luật của preset thi đấu. */
public record ControlSettings(int tile, Movement movement, String open, String flag, String chord, String pause,
        boolean questions) {
    public enum Movement { BOTH, ARROWS, WASD }
    public static final ControlSettings DEFAULT=new ControlSettings(0,Movement.BOTH,"SPACE","F","ENTER","P",false);

    public ControlSettings {
        if(!Set.of(0,22,28,32,40,48).contains(tile) || movement==null) throw new IllegalArgumentException();
        var reserved=new java.util.HashSet<String>();
        if(movement!=Movement.ARROWS) reserved.addAll(Set.of("W","A","S","D"));
        for(String key:new String[]{open,flag,chord,pause})
            if(key==null || !key.matches("[A-Z0-9]|SPACE|ENTER") || !reserved.add(key))
                throw new IllegalArgumentException("Invalid or conflicting shortcut");
    }

    public ControlSettings withTile(int value) { return new ControlSettings(value,movement,open,flag,chord,pause,questions); }
    public ControlSettings withQuestions(boolean value) { return new ControlSettings(tile,movement,open,flag,chord,pause,value); }
}
