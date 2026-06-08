package edu.unac.controller;

import edu.unac.model.Card;
import edu.unac.model.CardType;
import edu.unac.model.Deck;
import edu.unac.model.DeckFactory;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

class TestDeckFactory extends DeckFactory {

    private final AtomicReference<Deck> currentDeck = new AtomicReference<>(
            new Deck(List.of(new Card("0", CardType.NUMBER, 0)))
    );

    public void setDeck(Deck deck) {
        currentDeck.set(deck);
    }

    @Override
    public Deck createStandardDeck() {
        return currentDeck.get();
    }
}
