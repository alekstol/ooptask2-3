package org.example;
import org.example.game.HeartsGame;
import org.example.model.Player;
import org.example.strategy.CardCountingStrategy;
import org.example.strategy.ConsoleHumanStrategy;
import org.example.strategy.DangerAwareStrategy;
import org.example.strategy.LowestCardStrategy;
import org.example.view.ConsoleView;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
public class HumanMain {
    public static void main(String[] args) {
        long seed = 2024L;
        List<Player> players = List.of(
                new Player("Вы"),
                new Player("Бот-Аня"),
                new Player("Бот-Боря"),
                new Player("Бот-Вера"));
        HeartsGame game = new HeartsGame(seed, new ArrayList<>(players));
        game.setStrategy("Вы",       new ConsoleHumanStrategy());
        game.setStrategy("Бот-Аня",  new CardCountingStrategy());
        game.setStrategy("Бот-Боря", new DangerAwareStrategy());
        game.setStrategy("Бот-Вера", new LowestCardStrategy());
        ConsoleView view = new ConsoleView();
        while (!game.isGameOver(100)) {
            int before = game.getEvents().size();
            game.playRoundAndAdvance();
            game.getEvents().subList(before, game.getEvents().size())
                    .forEach(view::printEvent);
        }
        System.out.println("\nИгра окончена");
        players.stream()
                .sorted(Comparator.comparingInt(Player::getTotalScore))
                .forEach(p -> System.out.printf("%-10s всего: %d%n",
                        p.getName(), p.getTotalScore()));
    }
}