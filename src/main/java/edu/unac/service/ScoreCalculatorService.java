package edu.unac.service;

import edu.unac.model.Card;
import edu.unac.model.CardType;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ScoreCalculatorService {

    public int calculateScore(List<Card> hand) {
        int baseScore = hand.stream()
                .filter(c -> c.getType() == CardType.NUMBER || c.getType() == CardType.PLUS_POINTS)
                .mapToInt(Card::getNumericValue)
                .sum();

        if (hasReachedSevenDifferentCards(hand)) {
            baseScore += 15;
        }

        long multiplierCount = hand.stream()
                .filter(c -> c.getType() == CardType.MULTIPLIER)
                .count();

        return baseScore * (int) Math.pow(2, multiplierCount);
    }

    public boolean hasDuplicate(List<Card> hand) {
        List<Card> numberCards = hand.stream()
                .filter(c -> c.getType() == CardType.NUMBER)
                .collect(Collectors.toList());
        Set<String> uniqueCards = new HashSet<>();
        for (Card card : numberCards) {
            if (!uniqueCards.add(card.getValue())) {
                return true;
            }
        }
        return false;
    }

    public boolean hasReachedSevenDifferentCards(List<Card> hand) {
        long uniqueNumbers = hand.stream()
                .filter(c -> c.getType() == CardType.NUMBER)
                .map(Card::getValue)
                .distinct()
                .count();
        return uniqueNumbers >= 7;
    }
}
