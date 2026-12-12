package com.minefield.view;

import com.minefield.adventure.AdventureEngine.Turn;
import com.minefield.audio.AudioManager.Effect;
import com.minefield.engine.Board.Face;
import com.minefield.engine.Board.State;
import com.minefield.engine.GameRun.Command;
import java.util.EnumSet;
import java.util.List;

/** Ánh xạ lệnh và sự kiện đã áp dụng sang cue âm thanh. */
final class GameplayAudio {
    private static final List<Effect> PRIORITY = List.of(Effect.WIN, Effect.TIMEOUT, Effect.LOSS,
            Effect.SHIELD, Effect.HURT, Effect.MINE, Effect.HEAL, Effect.DOOR, Effect.PICKUP,
            Effect.ITEM, Effect.FLAG, Effect.UNFLAG, Effect.STEP);

    private GameplayAudio() {}

    static List<Effect> board(Command command, State previous, State state, Face face) {
        if (state != previous) {
            if (state == State.WON) return List.of(Effect.WIN);
            if (state == State.LOST) return command == Command.EXPIRE ? List.of(Effect.TIMEOUT)
                    : List.of(Effect.MINE, Effect.LOSS);
        }
        return switch (command) {
            case OPEN, CHORD -> List.of(Effect.OPEN);
            case MARK -> List.of(face == Face.FLAG ? Effect.FLAG : Effect.UNFLAG);
            default -> List.of();
        };
    }

    static List<Effect> adventure(Turn turn) {
        var cues = EnumSet.noneOf(Effect.class);
        for (var effect : turn.effects()) {
            var cue = switch (effect.event()) {
                case MOVED -> Effect.STEP;
                case FLAGGED -> Effect.FLAG;
                case UNFLAGGED -> Effect.UNFLAG;
                case TRIGGERED -> Effect.MINE;
                case DAMAGED -> Effect.HURT;
                case SHIELD_ACTIVATED, SHIELD_SPENT -> Effect.SHIELD;
                case HEALED -> Effect.HEAL;
                case TREASURE, KEY -> Effect.PICKUP;
                case DOOR -> Effect.DOOR;
                case MINE_DETECTED, LANTERN_LIT, TIME_EXTENDED, UNDONE -> Effect.ITEM;
                case WON -> Effect.WIN;
                case LOST_TIME -> Effect.TIMEOUT;
                case LOST_HP, LOST_MOVES -> Effect.LOSS;
                default -> null;
            };
            if (cue != null) cues.add(cue);
        }
        if (cues.size() > 1) cues.remove(Effect.STEP);
        return PRIORITY.stream().filter(cues::contains).limit(3).toList();
    }
}
