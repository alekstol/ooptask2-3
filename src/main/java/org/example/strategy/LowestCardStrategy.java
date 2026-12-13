package org.example.strategy;
import org.example.model.Card;
import org.example.model.GameState;
import java.util.Comparator;
import java.util.List;
/**
 * Выбирает самую младшую карту по достоинству (рангу), а не по масти.
 */
public class LowestCardStrategy implements Strategy {
    private static final Comparator<Card> BY_RANK =
            Comparator.comparingInt(c -> c.getRank().ordinal());
    @Override
    public Card chooseCard(List<Card> legalMoves, GameState state) {
        return legalMoves.stream().min(BY_RANK)
                .orElseThrow(() -> new IllegalStateException("Нет ходов"));
    }
}