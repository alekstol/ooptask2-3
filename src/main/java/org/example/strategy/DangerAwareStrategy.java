package org.example.strategy;
import org.example.model.*;
import java.util.Comparator;
import java.util.List;
/**
 * Бот, отслеживающий опасные масти. Если черви ещё не пробраны, но у нас их много —
 * сбрасываем их при первой возможности. Пиковую даму старается «скормить» соперникам,
 * если взятка не наша. В остальном — как CardCounting.
 */
public class DangerAwareStrategy extends TrackingStrategy {
    @Override
    public Card chooseCard(List<Card> legalMoves, GameState state) {
        boolean heartsUnbroken = !state.isHeartsBroken();
        long myHearts = legalMoves.stream()
                .filter(c -> c.getSuit() == Suit.HEARTS).count();
        if (heartsUnbroken && myHearts >= 3) {
            return legalMoves.stream()
                    .filter(c -> c.getSuit() == Suit.HEARTS)
                    .max(Comparator.naturalOrder())
                    .orElseThrow();
        }
        Card qs = new Card(Suit.SPADES, Rank.QUEEN);
        if (legalMoves.contains(qs) && !wouldWin(qs, state)) {
            return qs;
        }
        if (trickHasPenalty(state)) {
            return legalMoves.stream()
                    .filter(Card::isPenalty)
                    .max(Comparator.naturalOrder())
                    .orElseGet(() -> lowestSafe(legalMoves));
        }
        List<Card> winning = legalMoves.stream()
                .filter(c -> wouldWin(c, state) && !c.isPenalty())
                .toList();
        if (!winning.isEmpty())
            return winning.stream().min(Comparator.naturalOrder()).orElseThrow();
        Card safe = lowestSafe(legalMoves);
        if (safe != null) return safe;
        return legalMoves.stream()
                .min(Comparator.comparingInt(Card::penaltyPoints)
                        .thenComparing(Comparator.naturalOrder()))
                .orElseThrow();
    }
    private Card lowestSafe(List<Card> moves) {
        return moves.stream()
                .filter(c -> !c.isPenalty())
                .min(Comparator.naturalOrder())
                .orElse(null);
    }
}