package org.example.model;
import java.util.List;
import java.util.Set;
/**
 * Неизменяемый снимок состояния. Возвращается наружу из HeartsGame.
 * Механика работает с изменяемыми полями, а наружу отдаёт такой снимок.
 *
 * <p>Добавлено поле {@code trickPlayers} — имена игроков в порядке хода в текущей взятке.
 */
public final class GameState {
    private final List<Player> players;
    private final int roundNumber;
    private final List<Card> currentTrick;
    private final List<String> trickPlayers;
    private final Suit currentSuit;
    private final boolean heartsBroken;
    private final int trickLeader;
    private final Set<Card> playedCards;
    public GameState(List<Player> players, int roundNumber, List<Card> currentTrick,
                     Suit currentSuit, boolean heartsBroken, int trickLeader) {
        this(players, roundNumber, currentTrick, List.of(), currentSuit, heartsBroken, trickLeader, Set.of());
    }
    public GameState(List<Player> players, int roundNumber, List<Card> currentTrick,
                     List<String> trickPlayers, Suit currentSuit, boolean heartsBroken,
                     int trickLeader, Set<Card> playedCards) {
        this.players = List.copyOf(players);
        this.roundNumber = roundNumber;
        this.currentTrick = List.copyOf(currentTrick);
        this.trickPlayers = List.copyOf(trickPlayers);
        this.currentSuit = currentSuit;
        this.heartsBroken = heartsBroken;
        this.trickLeader = trickLeader;
        this.playedCards = Set.copyOf(playedCards);
    }
    public List<Player> getPlayers() { return players; }
    public int getRoundNumber() { return roundNumber; }
    public List<Card> getCurrentTrick() { return currentTrick; }
    public List<String> getTrickPlayers() { return trickPlayers; }
    public Suit getCurrentSuit() { return currentSuit; }
    public boolean isHeartsBroken() { return heartsBroken; }
    public int getTrickLeader() { return trickLeader; }
    public Set<Card> getPlayedCards() { return playedCards; }
    @Override
    public String toString() {
        return "GameState{round=" + roundNumber + ", trick=" + currentTrick +
                ", suit=" + currentSuit + ", broken=" + heartsBroken +
                ", played=" + playedCards.size() + "}";
    }
}