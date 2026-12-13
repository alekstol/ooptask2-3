package org.example.strategy;
import org.example.model.Card;
import org.example.model.GameState;
import org.example.model.Rank;
import org.example.model.Suit;
import java.util.Comparator;
import java.util.List;
/**
 * Бот, отслеживающий опасные масти. Если черви ещё не пробиты, но у нас их много —
 * сбрасываем их при первой возможности. Пиковую даму старается «скормить» соперникам,
 * если взятка не наша. В остальном — как CardCounting.
 * Сравнение карт идёт по рангу, а не по масти.
 */
public class DangerAwareStrategy extends TrackingStrategy {

    private static final Comparator<Card> BY_RANK =
            Comparator.comparingInt(c -> c.getRank().ordinal());
    @Override
    public Card chooseCard(List<Card> legalMoves, GameState state) {
        boolean heartsUnbroken = !state.isHeartsBroken();
        long myHearts = legalMoves.stream()
                .filter(c -> c.getSuit() == Suit.HEARTS).count();
        if (heartsUnbroken && myHearts >= 3) {
            return legalMoves.stream()
                    .filter(c -> c.getSuit() == Suit.HEARTS)
                    .max(BY_RANK)
                    .orElseThrow();
        }
        Card qs = new Card(Suit.SPADES, Rank.QUEEN);
        if (legalMoves.contains(qs) && !wouldWin(qs, state)) {
            return qs;
        }
        if (trickHasPenalty(state)) {
            return legalMoves.stream()
                    .filter(Card::isPenalty)
                    .max(BY_RANK)
                    .orElseGet(() -> lowestSafe(legalMoves));
        }
        List<Card> winning = legalMoves.stream()
                .filter(c -> wouldWin(c, state) && !c.isPenalty())
                .toList();
        if (!winning.isEmpty()) {
            return winning.stream().min(BY_RANK).orElseThrow();
        }
        Card safe = lowestSafe(legalMoves);
        if (safe != null) return safe;
        return legalMoves.stream()
                .min(Comparator.comparingInt(Card::penaltyPoints)
                        .thenComparing(BY_RANK))
                .orElseThrow();
    }
    private Card lowestSafe(List<Card> moves) {
        return moves.stream()
                .filter(c -> !c.isPenalty())
                .min(BY_RANK)
                .orElse(null);
    }
}