package org.example.view;
import org.example.model.GameEvent;
/**
 * Слой вывода: печатает сообщения событий.
 */
public class ConsoleView {
    public void printEvent(GameEvent e) {
        switch (e.getType()) {
            case DEAL -> System.out.println("\n=== " + e.getMessage() + " ===");
            case PASS -> System.out.println(e.getMessage());
            case PLAY -> System.out.println("  " + e.getMessage());
            case TRICK_END -> System.out.println("→ " + e.getMessage());
            case ROUND_END -> System.out.println("\n*** " + e.getMessage() + " ***");
            case GAME_END -> System.out.println("\n=== " + e.getMessage() + " ===");
        }
    }
}