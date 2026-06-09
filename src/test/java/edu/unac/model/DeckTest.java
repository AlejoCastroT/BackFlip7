package edu.unac.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DeckTest {

    @Test
    void drawReturnsCardsInOrderAndTracksRemainingCards() {
        Card first = new Card("1", CardType.NUMBER, 1);
        Card second = new Card("Congelar", CardType.FREEZE, 0);
        Deck deck = new Deck(List.of(first, second));

        assertEquals(2, deck.getRemainingCards());
        assertEquals("1", deck.draw().getValue());
        assertEquals(1, deck.getRemainingCards());
        assertEquals("Congelar", deck.draw().getValue());
        assertEquals(0, deck.getRemainingCards());
    }

    @Test
    void drawThrowsWhenDeckIsEmpty() {
        Deck deck = new Deck(List.of());

        assertThrows(IllegalStateException.class, deck::draw);
    }
}
