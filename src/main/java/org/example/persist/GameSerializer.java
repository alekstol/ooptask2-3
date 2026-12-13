package org.example.persist;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.example.game.HeartsGame;
import org.example.model.Card;
import org.example.model.GameState;
import org.example.model.Player;
import org.example.model.Rank;
import org.example.model.Suit;
import org.example.strategy.Strategy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Сохранение и загрузка состояния партии в JSON.
 * При загрузке полностью восстанавливает состояние через специальный конструктор {@link HeartsGame}.
 */
public class GameSerializer {

    private final ObjectMapper mapper = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT);

    /**
     * Сохраняет снимок состояния игры в JSON-файл.
     */
    public void save(HeartsGame game, long seed, int maxScore, Path file) throws IOException {
        GameState st = game.snapshot();
        GameSnapshot snap = new GameSnapshot(
                seed,
                st.getRoundNumber(),
                maxScore,
                st.getPlayers().stream()
                        .map(p -> new GameSnapshot.PlayerDto(
                                p.getName(), toDto(p.getHand()),
                                p.getTotalScore(), p.getRoundScore()))
                        .toList(),
                toDto(st.getCurrentTrick()),
                st.getCurrentSuit() == null ? null : st.getCurrentSuit().name(),
                st.isHeartsBroken(),
                st.getTrickLeader(),
                toDto(new ArrayList<>(st.getPlayedCards()))
        );
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) Files.createDirectories(parent);
        mapper.writeValue(file.toFile(), snap);
    }

    /**
     * Загружает игру из JSON-файла и восстанавливает полное состояние.
     * Требует, чтобы для каждого игрока из файла была передана стратегия.
     */
    public LoadedGame load(Path file, Map<String, Strategy> strategies) throws IOException {
        GameSnapshot snap = mapper.readValue(file.toFile(), GameSnapshot.class);

        List<Player> players = snap.players().stream()
                .map(dto -> {
                    Player p = new Player(dto.name());
                    dto.hand().forEach(c -> p.addCard(fromDto(c)));
                    p.setTotalScore(dto.totalScore());
                    p.setRoundScore(dto.roundScore());
                    return p;
                })
                .collect(Collectors.toCollection(ArrayList::new));

        for (Player p : players) {
            if (!strategies.containsKey(p.getName())) {
                throw new IllegalArgumentException("Нет стратегии для игрока: " + p.getName());
            }
        }

        Suit suit = snap.currentSuit() == null ? null : Suit.valueOf(snap.currentSuit());
        Set<Card> played = snap.playedCards().stream()
                .map(this::fromDto)
                .collect(Collectors.toCollection(HashSet::new));
        List<Card> trick = snap.currentTrick().stream()
                .map(this::fromDto)
                .collect(Collectors.toCollection(ArrayList::new));

        HeartsGame game = new HeartsGame(
                snap.seed(), players,
                snap.roundNumber(),
                trick,
                suit,
                snap.heartsBroken(),
                snap.trickLeader(),
                played);

        strategies.forEach(game::setStrategy);
        return new LoadedGame(game, snap.maxScore(), snap.seed());
    }

    private List<GameSnapshot.CardDto> toDto(List<Card> cards) {
        return cards.stream()
                .map(c -> new GameSnapshot.CardDto(c.getSuit().name(), c.getRank().name()))
                .toList();
    }

    private Card fromDto(GameSnapshot.CardDto dto) {
        return new Card(Suit.valueOf(dto.suit()), Rank.valueOf(dto.rank()));
    }

    /**
     * Результат загрузки: восстановленная игра и метаданные.
     */
    public record LoadedGame(HeartsGame game, int maxScore, long seed) {}
}