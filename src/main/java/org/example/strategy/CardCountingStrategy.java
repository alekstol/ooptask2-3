package org.example.strategy;
import org.example.model.*;
import java.util.Comparator;
import java.util.List;
/**
 * Бот с подсчётом карт: не берёт штрафные взятки, сбрасывает дорогие штрафные,
 * когда взятка уже «отравлена», и берёт младшей из выигрышных, когда это безопасно.
 */
public class CardCountingStrategy extends TrackingStrategy {
    @Override
    public Card chooseCard(List<Card> legalMoves, GameState state) {
        if (trickHasPenalty(state)) {
            return legalMoves.stream()
                    .filter(Card::isPenalty)
                    .max(Comparator.naturalOrder())
                    .orElseGet(() -> lowestSafe(legalMoves));
        }
        List<Card> winning = legalMoves.stream()
                .filter(c -> wouldWin(c, state))
                .filter(c -> !c.isPenalty())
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