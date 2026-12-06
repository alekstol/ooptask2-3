package org.example.tournament;
import org.example.game.HeartsGame;
import org.example.model.Player;
import org.example.strategy.Strategy;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
/**
 * Турнир: N партий с разными seed, параллельно через ExecutorService.
 * Статистика по стратегиям собирается через Stream API.
 * Стратегии не потокобезопасны (RandomStrategy), поэтому фабрика создаёт
 * свой экземпляр на каждую партию.
 */
public class Tournament {
    public record StrategyFactory(String name, Supplier<Strategy> supplier) {}
    private final List<StrategyFactory> factories;
    private final int games;
    private final int maxScore;
    private final long baseSeed;
    public Tournament(List<StrategyFactory> factories, int games, int maxScore, long baseSeed) {
        if (factories.size() < 3 || factories.size() > 4)
            throw new IllegalArgumentException("Нужно 3–4 стратегии");
        this.factories = List.copyOf(factories);
        this.games = games;
        this.maxScore = maxScore;
        this.baseSeed = baseSeed;
    }
    public TournamentStats run() throws InterruptedException, ExecutionException {
        ExecutorService pool = Executors.newFixedThreadPool(
                Math.min(Runtime.getRuntime().availableProcessors(), 8));
        try {
            List<Future<GameOutcome>> futures = IntStream.range(0, games)
                    .mapToObj(i -> pool.submit(() -> playOne(baseSeed + i, i)))
                    .toList();
            List<GameOutcome> outcomes = new ArrayList<>(games);
            for (Future<GameOutcome> f : futures) outcomes.add(f.get());
            return aggregate(outcomes);
        } finally {
            pool.shutdown();
            pool.awaitTermination(30, TimeUnit.SECONDS);
        }
    }
    private GameOutcome playOne(long seed, int gameIndex) {
        List<Player> players = factories.stream()
                .map(f -> new Player(f.name() + "#" + gameIndex))
                .toList();
        HeartsGame game = new HeartsGame(seed, new ArrayList<>(players));
        for (int i = 0; i < factories.size(); i++) {
            StrategyFactory f = factories.get(i);
            game.setStrategy(players.get(i).getName(), f.supplier().get());
        }
        game.playGame(maxScore);
        Map<String, Integer> scores = players.stream()
                .collect(Collectors.toMap(Player::getName, Player::getTotalScore,
                        (a, b) -> a, LinkedHashMap::new));
        String winner = players.stream()
                .min(Comparator.comparingInt(Player::getTotalScore))
                .map(Player::getName).orElse(null);
        return new GameOutcome(seed, scores, winner, gameIndex);
    }
    private TournamentStats aggregate(List<GameOutcome> outcomes) {
        Map<String, List<Integer>> scoresByStrategy = new HashMap<>();
        Map<String, Long> winsByStrategy = new HashMap<>();
        for (GameOutcome o : outcomes) {
            winsByStrategy.merge(strategyOf(o.winner()), 1L, Long::sum);
            o.scores().forEach((playerName, score) ->
                    scoresByStrategy.computeIfAbsent(strategyOf(playerName), k -> new ArrayList<>())
                            .add(score));
        }
        Map<String, StrategyStat> stats = scoresByStrategy.entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        e -> {
                            IntSummaryStatistics s = e.getValue().stream()
                                    .mapToInt(Integer::intValue).summaryStatistics();
                            return new StrategyStat(
                                    e.getKey(),
                                    winsByStrategy.getOrDefault(e.getKey(), 0L),
                                    s.getCount(),
                                    s.getAverage(),
                                    s.getMin(),
                                    s.getMax());
                        },
                        (a, b) -> a,
                        LinkedHashMap::new));
        return new TournamentStats(games, outcomes, stats);
    }
    private String strategyOf(String playerName) {
        int hash = playerName.lastIndexOf('#');
        return hash < 0 ? playerName : playerName.substring(0, hash);
    }
    public record GameOutcome(long seed, Map<String, Integer> scores, String winner, int gameIndex) {}
    public record StrategyStat(String strategy, long wins, long games,
                               double avgScore, int minScore, int maxScore) {}
    public record TournamentStats(int games, List<GameOutcome> outcomes,
                                  Map<String, StrategyStat> byStrategy) {}
}
