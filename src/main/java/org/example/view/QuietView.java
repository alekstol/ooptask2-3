package org.example.view;
import org.example.model.GameEvent;
import org.example.model.GameState;
/**
 * Тихий слой вывода: печатает только итоги взяток, раундов и игры.
 */
public class QuietView {
    public void printEvent(GameEvent e) {
        switch (e.getType()) {
            case TRICK_END, ROUND_END, GAME_END -> System.out.println(e.getMessage());
            default -> { }
        }
    }
    public void printState(GameState s) {
        System.out.println("\nРаунд " + s.getRoundNumber());
        for (var p : s.getPlayers()) {
            System.out.printf("%-10s рук: %2d | всего: %3d%n",
                    p.getName(), p.getHand().size(), p.getTotalScore());
        }
    }
}