package org.example.strategy;
import org.example.model.Card;
import org.example.model.GameState;
import java.util.Comparator;
import java.util.List;
/**
 * Бот с подсчётом карт: не берёт штрафные взятки, сбрасывает дорогие штрафные,
 * когда взятка уже «отравлена», и берёт младшей из выигрышных, когда это безопасно.
 * Сравнение карт идёт по рангу, а не по масти.
 */
public class CardCountingStrategy extends TrackingStrategy {
    private static final Comparator<Card> BY_RANK =
            Comparator.comparingInt(c -> c.getRank().ordinal());
    @Override
    public Card chooseCard(List<Card> legalMoves, GameState state) {
        if (trickHasPenalty(state)) {
            return legalMoves.stream()
                    .filter(Card::isPenalty)
                    .max(BY_RANK)
                    .orElseGet(() -> lowestSafe(legalMoves));
        }
        List<Card> winning = legalMoves.stream()
                .filter(c -> wouldWin(c, state))
                .filter(c -> !c.isPenalty())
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