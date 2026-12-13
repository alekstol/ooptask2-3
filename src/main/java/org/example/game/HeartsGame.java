package org.example.game;
import org.example.model.Card;
import org.example.model.GameEvent;
import org.example.model.GameState;
import org.example.model.IllegalMoveException;
import org.example.model.Player;
import org.example.model.Rank;
import org.example.model.Suit;
import org.example.strategy.ConsoleHumanStrategy;
import org.example.strategy.Strategy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
/**
 * Механика игры «Червы». Не пишет в консоль — только накапливает GameEvent.
 * Все случайные величины берутся из одного Random с зерном,
 * поэтому при одинаковом зерне партия воспроизводима.
 */
public class HeartsGame {
    private static final int MAX_SCORE_DEFAULT = 100;
    private static final int PASS_COUNT = 3;
    private final Random random;
    private final List<Player> players;
    private final Map<String, Strategy> strategies = new LinkedHashMap<>();
    private final List<GameEvent> events = new ArrayList<>();
    private final Set<Card> playedCards;
    private int roundNumber = 0;
    private List<Card> currentTrick = new ArrayList<>();
    private List<String> trickPlayerNames = new ArrayList<>();
    private Suit currentSuit = null;
    private boolean heartsBroken = false;
    private int trickLeader = 0;
    private int lastTrickWinner = -1;
    private boolean firstTrickOfRound = false;
    public HeartsGame(long seed, List<Player> players) {
        if (players == null || players.size() < 3)
            throw new IllegalArgumentException("Нужно минимум 3 игрока");
        this.random = new Random(seed);
        this.players = new ArrayList<>(players);
        this.playedCards = new HashSet<>();
    }

    public HeartsGame(long seed, List<Player> players,
                      int roundNumber,
                      List<Card> currentTrick,
                      Suit currentSuit,
                      boolean heartsBroken,
                      int trickLeader,
                      Set<Card> playedCards) {
        if (players == null || players.size() < 3)
            throw new IllegalArgumentException("Нужно минимум 3 игрока");
        this.random = new Random(seed);
        this.players = new ArrayList<>(players);
        this.roundNumber = roundNumber;
        this.currentTrick = new ArrayList<>(currentTrick);
        this.currentSuit = currentSuit;
        this.heartsBroken = heartsBroken;
        this.trickLeader = trickLeader;
        this.playedCards = new HashSet<>(playedCards);
    }

    public void setStrategy(String playerName, Strategy s) {
        strategies.put(playerName, Objects.requireNonNull(s));
    }

    public List<GameEvent> getEvents() {
        return Collections.unmodifiableList(events);
    }

    public GameState snapshot() {
        return new GameState(players, roundNumber, currentTrick, trickPlayerNames,
                currentSuit, heartsBroken, trickLeader, playedCards);
    }

    public void playGame(int maxScore) {
        players.forEach(Player::resetTotalScore);
        roundNumber = 0;
        trickLeader = 0;
        lastTrickWinner = -1;
        events.clear();
        while (!isGameOver(maxScore)) {
            playRound();
            roundNumber++;
        }
        events.add(new GameEvent(GameEvent.Type.GAME_END,
                "Игра окончена. Итог: " + scoreSummary()));
    }

    public void playGame() {
        playGame(MAX_SCORE_DEFAULT);
    }

    public boolean isGameOver(int maxScore) {
        return players.stream().anyMatch(p -> p.getTotalScore() >= maxScore);
    }

    private String scoreSummary() {
        StringBuilder sb = new StringBuilder();
        for (Player p : players) {
            sb.append(p.getName()).append("=").append(p.getTotalScore()).append(" ");
        }
        return sb.toString().trim();
    }

    public RoundResult playRound() {
        dealCards();
        passCards();
        int tricks = players.get(0).handSize();
        for (int i = 0; i < tricks; i++) {
            playTrick();
        }
        return endRound();
    }

    public RoundResult playRoundAndAdvance() {
        RoundResult result = playRound();
        roundNumber++;
        return result;
    }

    private void dealCards() {
        List<Card> deck = new ArrayList<>(52);
        for (Suit s : Suit.values()) {
            for (Rank r : Rank.values()) {
                deck.add(new Card(s, r));
            }
        }
        Collections.shuffle(deck, random);
        players.forEach(Player::clearHand);
        playedCards.clear();
        int idx = 0;
        for (Card c : deck) {
            players.get(idx % players.size()).addCard(c);
            idx++;
        }
        events.add(new GameEvent(GameEvent.Type.DEAL, "Раздача: " + players.size() + " игроков"));
    }

    void passCards() {
        int n = players.size();
        int dir = (n == 4) ? (roundNumber % 3) : (roundNumber % 2);

        String direction = switch (dir) {
            case 0 -> "влево";
            case 1 -> "вправо";
            default -> "через одного";
        };

        List<List<Card>> toPass = new ArrayList<>();
        for (Player p : players) {
            List<Card> hand = p.getHand();
            Strategy s = strategies.get(p.getName());
            List<Card> chosen;
            if (s instanceof ConsoleHumanStrategy human) {
                chosen = human.choosePassCards(hand, PASS_COUNT, direction);
            } else {
                chosen = hand.stream()
                        .sorted(Comparator.naturalOrder())
                        .limit(PASS_COUNT)
                        .toList();
            }
            toPass.add(new ArrayList<>(chosen));
        }

        for (int i = 0; i < n; i++) {
            for (Card c : toPass.get(i)) {
                players.get(i).removeCard(c);
            }
        }

        for (int i = 0; i < n; i++) {
            int target;
            if (dir == 0) target = (i + 1) % n;
            else if (dir == 1) target = (i - 1 + n) % n;
            else target = (i + n / 2) % n;
            for (Card c : toPass.get(i)) {
                players.get(target).addCard(c);
            }
        }

        Card twoOfClubs = new Card(Suit.CLUBS, Rank.TWO);
        trickLeader = -1;
        for (int i = 0; i < n; i++) {
            if (players.get(i).hasCard(twoOfClubs)) {
                trickLeader = i;
                break;
            }
        }
        if (trickLeader < 0) {
            throw new IllegalStateException("2♣ не найдена ни у кого после передачи");
        }
        firstTrickOfRound = true;

        events.add(new GameEvent(GameEvent.Type.PASS, "Передача " + direction +
                ". Первым ходит " + players.get(trickLeader).getName()));
    }

    void playTrick() {
        currentTrick.clear();
        trickPlayerNames.clear();
        currentSuit = null;

        for (int step = 0; step < players.size(); step++) {
            int idx = (trickLeader + step) % players.size();
            Player p = players.get(idx);
            List<Card> legal = legalMoves(p);
            if (legal.isEmpty())
                throw new IllegalStateException("Нет допустимых ходов у " + p.getName());
            Strategy s = strategies.get(p.getName());
            if (s == null)
                throw new IllegalStateException("Нет стратегии у " + p.getName());
            Card chosen = s.chooseCard(legal, snapshot());
            playCard(p, chosen);
        }

        int bestIdx = 0;
        for (int i = 1; i < currentTrick.size(); i++) {
            Card c = currentTrick.get(i);
            if (c.getSuit() == currentSuit &&
                    (currentTrick.get(bestIdx).getSuit() != currentSuit ||
                            c.compareTo(currentTrick.get(bestIdx)) > 0)) {
                bestIdx = i;
            }
        }

        int winner = (trickLeader + bestIdx) % players.size();
        lastTrickWinner = winner;
        int points = currentTrick.stream().mapToInt(Card::penaltyPoints).sum();

        if (points > 0) {
            players.get(winner).addRoundScore(points);
            events.add(new GameEvent(GameEvent.Type.TRICK_END,
                    "Взятку взял " + players.get(winner).getName() + ", +" + points));
        } else {
            events.add(new GameEvent(GameEvent.Type.TRICK_END,
                    "Взятку взял " + players.get(winner).getName() + ", без очков"));
        }

        trickLeader = winner;
        firstTrickOfRound = false;
    }

    public List<Card> legalMoves(Player p) {
        List<Card> hand = p.getHand();
        if (hand.isEmpty()) return List.of();

        if (firstTrickOfRound) {
            Card twoOfClubs = new Card(Suit.CLUBS, Rank.TWO);
            if (hand.contains(twoOfClubs)) {
                return List.of(twoOfClubs);
            }
        }

        if (currentSuit == null) {
            List<Card> noHearts = hand.stream()
                    .filter(c -> c.getSuit() != Suit.HEARTS)
                    .toList();
            if (!heartsBroken && !noHearts.isEmpty()) return noHearts;
            return hand;
        }

        List<Card> inSuit = hand.stream()
                .filter(c -> c.getSuit() == currentSuit)
                .toList();
        if (!inSuit.isEmpty()) return inSuit;

        List<Card> noHearts = hand.stream()
                .filter(c -> c.getSuit() != Suit.HEARTS)
                .toList();
        if (!heartsBroken && !noHearts.isEmpty()) return noHearts;
        return hand;
    }

    public void playCard(Player p, Card c) {
        if (!p.hasCard(c))
            throw new IllegalMoveException("Карты " + c + " нет в руке игрока " + p.getName());
        if (!legalMoves(p).contains(c))
            throw new IllegalMoveException("Недопустимый ход: " + c + " (масть хода " + currentSuit + ")");

        p.removeCard(c);
        currentTrick.add(c);
        trickPlayerNames.add(p.getName());
        playedCards.add(c);
        if (currentSuit == null) currentSuit = c.getSuit();
        if (c.getSuit() == Suit.HEARTS) heartsBroken = true;
        events.add(new GameEvent(GameEvent.Type.PLAY, p.getName() + " → " + c));
    }

    RoundResult endRound() {
        int totalPenalty = players.stream().mapToInt(Player::getRoundScore).sum();
        boolean shootMoon = totalPenalty == 26 &&
                players.stream().anyMatch(p -> p.getRoundScore() == 26);

        Map<String, Integer> scores = new LinkedHashMap<>();
        for (Player p : players) {
            if (shootMoon && p.getRoundScore() == 26) {
                p.setRoundScore(0);
            } else if (shootMoon) {
                p.setRoundScore(26);
            }
            scores.put(p.getName(), p.getRoundScore());
            p.commitRoundScore();
        }

        events.add(new GameEvent(GameEvent.Type.ROUND_END,
                "Раунд " + roundNumber + ": " + scores + (shootMoon ? " (забрал всё!)" : "")));

        currentTrick.clear();
        trickPlayerNames.clear();
        currentSuit = null;
        heartsBroken = false;
        firstTrickOfRound = false;
        return new RoundResult(scores, shootMoon);
    }
}