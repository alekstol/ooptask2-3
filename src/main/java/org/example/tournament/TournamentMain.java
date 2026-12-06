package org.example.tournament;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.example.strategy.*;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
/**
 * Точка входа турнира: 1000 партий, параллельно, со статистикой по стратегиям.
 * Печатает таблицу (отсортирована по числу побед), строку с лучшей стратегией
 * и пишет tournament-stats.json.
 */
public class TournamentMain {
    public static void main(String[] args) throws Exception {
        long baseSeed = 2024L;
        List<Tournament.StrategyFactory> factories = List.of(
                new Tournament.StrategyFactory("Lowest", LowestCardStrategy::new),
                new Tournament.StrategyFactory("Highest", HighestCardStrategy::new),
                new Tournament.StrategyFactory("CardCounting", CardCountingStrategy::new),
                new Tournament.StrategyFactory("DangerAware", DangerAwareStrategy::new)
        );
        Tournament t = new Tournament(factories, 1000, 100, baseSeed);
        Tournament.TournamentStats stats = t.run();
        System.out.printf(Locale.ROOT, "Партий: %d%n", stats.games());
        System.out.printf(Locale.ROOT, "%-14s %6s %6s %10s %5s %5s%n",
                "Стратегия", "Побед", "Игр", "Ср.счёт", "Мин", "Макс");
        stats.byStrategy().values().stream()
                .sorted(Comparator.comparingLong(Tournament.StrategyStat::wins).reversed())
                .forEach(s -> System.out.printf(Locale.ROOT,
                        "%-14s %6d %6d %10.2f %5d %5d%n",
                        s.strategy(), s.wins(), s.games(),
                        s.avgScore(), s.minScore(), s.maxScore()));
        stats.byStrategy().values().stream()
                .max(Comparator.comparingLong(Tournament.StrategyStat::wins))
                .ifPresent(best -> System.out.printf(Locale.ROOT,
                        "Лучшая стратегия: %s (%d побед, ср. счёт %.2f)%n",
                        best.strategy(), best.wins(), best.avgScore()));
        new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT)
                .writeValue(Path.of("tournament-stats.json").toFile(), stats);
    }
}