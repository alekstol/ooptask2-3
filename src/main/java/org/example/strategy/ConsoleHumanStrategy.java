package org.example.strategy;
import org.example.model.Card;
import org.example.model.GameState;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
/**
 * Стратегия «человек за консолью».
 * Печатает контекст текущей взятки и допустимые карты, затем ждёт выбор пользователя.
 * Показывает всю руку, кто ходил в взятке и кто сейчас её берёт.
 */
public class ConsoleHumanStrategy implements Strategy {
    private final BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
    public List<Card> choosePassCards(List<Card> hand, int count, String direction) {
        System.out.println("\nПередача карт (" + direction + ")");
        System.out.println("Ваша рука:");
        for (int i = 0; i < hand.size(); i++) {
            System.out.printf("  %2d) %s%n", i + 1, hand.get(i));
        }
        System.out.println("Выберите " + count + " карты для передачи.");
        System.out.println("Совет: сбрасывайте опасные (Q♠, старшие черви) или бесполезные младшие карты.");
        List<Card> chosen = new ArrayList<>();
        while (chosen.size() < count) {
            System.out.print("Номер карты (" + (chosen.size() + 1) + "/" + count + "): ");
            try {
                String line = in.readLine();
                if (line == null) throw new IllegalStateException("Ввод закрыт");
                int idx = Integer.parseInt(line.trim()) - 1;
                if (idx < 0 || idx >= hand.size()) {
                    System.out.println("Нет такого номера.");
                    continue;
                }
                Card c = hand.get(idx);
                if (chosen.contains(c)) {
                    System.out.println("Эта карта уже выбрана.");
                    continue;
                }
                chosen.add(c);
            } catch (NumberFormatException e) {
                System.out.println("Введите число.");
            } catch (IOException e) {
                throw new IllegalStateException("Ошибка чтения ввода", e);
            }
        }
        System.out.println("Вы передаёте: " + chosen);
        return chosen;
    }
    @Override
    public Card chooseCard(List<Card> legalMoves, GameState state) {
        printContext(state, legalMoves);

        while (true) {
            System.out.print("Ваш выбор (номер карты): ");
            try {
                String line = in.readLine();
                if (line == null) throw new IllegalStateException("Ввод закрыт");
                int choice = Integer.parseInt(line.trim());
                if (choice >= 1 && choice <= legalMoves.size()) {
                    return legalMoves.get(choice - 1);
                }
                System.out.println("Нет такого номера. Попробуйте снова.");
            } catch (NumberFormatException e) {
                System.out.println("Введите число.");
            } catch (IOException e) {
                throw new IllegalStateException("Ошибка чтения ввода", e);
            }
        }
    }
    /**
     * Печатает контекст хода: кто ходил, кто берёт, допустимые карты.
     * Без подсказок «возьмёт / не возьмёт».
     */
    private void printContext(GameState state, List<Card> legalMoves) {
        System.out.println("\nВаш ход");
        if (state.getCurrentTrick().isEmpty()) {
            System.out.println("Вы ходите ПЕРВЫМ. Задаёте масть взятки.");
            System.out.println("Черви пробиты: " + (state.isHeartsBroken() ? "да" : "нет"));
            if (!state.isHeartsBroken()) {
                System.out.println("Нельзя ходить червями первым (если есть не-черви).");
            }
        } else {
            System.out.println("Текущая взятка:");
            List<Card> trick = state.getCurrentTrick();
            List<String> names = state.getTrickPlayers();
            for (int i = 0; i < trick.size(); i++) {
                String who = i < names.size() ? names.get(i) : "?";
                System.out.printf("  %s → %s%n", who, trick.get(i));
            }
            System.out.println("Масть хода: " + state.getCurrentSuit());
            Card best = trick.stream()
                    .filter(c -> c.getSuit() == state.getCurrentSuit())
                    .max(Comparator.naturalOrder())
                    .orElse(null);
            if (best != null) {
                int idx = trick.indexOf(best);
                String who = idx < names.size() ? names.get(idx) : "?";
                System.out.println("Сейчас берёт: " + best + " (" + who + ")");
            }
        }
        System.out.println("\nДопустимые карты:");
        for (int i = 0; i < legalMoves.size(); i++) {
            Card c = legalMoves.get(i);
            String note = c.isPenalty() ? "  ← штрафная (" + c.penaltyPoints() + " очк.)" : "";
            System.out.printf("  %2d) %s%s%n", i + 1, c, note);
        }
    }
}