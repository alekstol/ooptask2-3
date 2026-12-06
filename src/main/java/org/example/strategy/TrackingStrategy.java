package org.example.strategy;
import org.example.model.*;
import java.util.*;
import java.util.stream.IntStream;
/**
 * Бот, отслеживающий вышедшие карты. Базовые предикаты для наследников.
 */
public abstract class TrackingStrategy implements Strategy {
    /** Все достоинства строго выше данной в той же масти, ещё не вышедшие. */
    protected List<Card> higherUnplayed(Card c, GameState st) {
        return IntStream.range(c.getRank().ordinal() + 1, Rank.values().length)
                .mapToObj(i -> new Card(c.getSuit(), Rank.values()[i]))
                .filter(x -> !st.getPlayedCards().contains(x))
                .toList();
    }
    /** Может ли карта взять текущую взятку. */
    protected boolean wouldWin(Card c, GameState st) {
        if (st.getCurrentSuit() == null) return false;
        if (c.getSuit() != st.getCurrentSuit()) return false;
        return st.getCurrentTrick().stream()
                .filter(x -> x.getSuit() == st.getCurrentSuit())
                .allMatch(x -> c.compareTo(x) > 0);
    }
    /** Взятка уже содержит штраф. */
    protected boolean trickHasPenalty(GameState st) {
        return st.getCurrentTrick().stream().anyMatch(Card::isPenalty);
    }
    /** Сколько червей ещё не вышло. */
    protected long remainingHearts(GameState st) {
        long played = st.getPlayedCards().stream()
                .filter(c -> c.getSuit() == Suit.HEARTS).count();
        return 13 - played;
    }
    /** Дама пик уже вышла. */
    protected boolean queenOfSpadesPlayed(GameState st) {
        return st.getPlayedCards().contains(new Card(Suit.SPADES, Rank.QUEEN));
    }
}
