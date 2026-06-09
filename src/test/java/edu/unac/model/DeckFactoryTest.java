package edu.unac.model;

import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DeckFactoryTest {

    @Test
    void createStandardDeckBuildsTheExpectedCardDistribution() {
        Deck deck = new DeckFactory().createStandardDeck();

        assertEquals(94, deck.getRemainingCards());

        Map<CardType, Integer> counts = new EnumMap<>(CardType.class);
        while (deck.getRemainingCards() > 0) {
            Card card = deck.draw();
            counts.merge(card.getType(), 1, Integer::sum);
        }

        assertEquals(79, counts.get(CardType.NUMBER));
        assertEquals(3, counts.get(CardType.SECOND_CHANCE));
        assertEquals(3, counts.get(CardType.FREEZE));
        assertEquals(3, counts.get(CardType.FLIP_THREE));
        assertEquals(5, counts.get(CardType.PLUS_POINTS));
        assertEquals(1, counts.get(CardType.MULTIPLIER));
        assertEquals(0, deck.getRemainingCards());
    }
}
