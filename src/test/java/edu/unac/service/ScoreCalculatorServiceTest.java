package edu.unac.service;

import edu.unac.model.Card;
import edu.unac.model.CardType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScoreCalculatorServiceTest {

    private final ScoreCalculatorService service = new ScoreCalculatorService();

    @Test
    void calculateScoreAddsBasePointsAndMultiplier() {
        List<Card> hand = List.of(
                new Card("5", CardType.NUMBER, 5),
                new Card("+10", CardType.PLUS_POINTS, 10),
                new Card("x2", CardType.MULTIPLIER, 2)
        );

        assertEquals(30, service.calculateScore(hand));
    }

    @Test
    void calculateScoreAddsFlip7BonusForSevenUniqueNumbers() {
        List<Card> hand = IntStream.rangeClosed(1, 7)
                .mapToObj(i -> new Card(String.valueOf(i), CardType.NUMBER, i))
                .toList();

        assertEquals(43, service.calculateScore(hand));
    }

    @Test
    void calculateScoreReturnsBasePointsWhenNoSpecialRulesApply() {
        List<Card> hand = List.of(
                new Card("4", CardType.NUMBER, 4),
                new Card("+2", CardType.PLUS_POINTS, 2)
        );

        assertEquals(6, service.calculateScore(hand));
    }

    @Test
    void hasDuplicateDetectsRepeatedNumberCards() {
        List<Card> hand = List.of(
                new Card("3", CardType.NUMBER, 3),
                new Card("3", CardType.NUMBER, 3),
                new Card("Congelar", CardType.FREEZE, 0)
        );

        assertTrue(service.hasDuplicate(hand));
    }

    @Test
    void hasReachedSevenDifferentCardsRequiresSevenUniqueNumbers() {
        List<Card> hand = IntStream.rangeClosed(1, 6)
                .mapToObj(i -> new Card(String.valueOf(i), CardType.NUMBER, i))
                .toList();

        assertFalse(service.hasReachedSevenDifferentCards(hand));
    }

    @Test
    void hasDuplicateReturnsFalseForUniqueNumbers() {
        List<Card> hand = List.of(
                new Card("1", CardType.NUMBER, 1),
                new Card("2", CardType.NUMBER, 2),
                new Card("Congelar", CardType.FREEZE, 0)
        );

        assertFalse(service.hasDuplicate(hand));
    }

    @Test
    void hasReachedSevenDifferentCardsReturnsTrueForSevenUniqueNumbers() {
        List<Card> hand = IntStream.rangeClosed(1, 7)
                .mapToObj(i -> new Card(String.valueOf(i), CardType.NUMBER, i))
                .toList();

        assertTrue(service.hasReachedSevenDifferentCards(hand));
    }
}
