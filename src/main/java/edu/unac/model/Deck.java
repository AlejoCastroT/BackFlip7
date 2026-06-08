package edu.unac.model;

import java.util.ArrayList;
import java.util.List;

public class Deck {
    private final List<Card> cards;

    // Este es el constructor que IntelliJ te estaba pidiendo
    public Deck(List<Card> cards) {
        this.cards = new ArrayList<>(cards);
    }

    // Método para sacar una carta del mazo
    public Card draw() {
        if (cards.isEmpty()) {
            throw new IllegalStateException("¡No quedan más cartas en el mazo!");
        }
        // Sacamos la carta de arriba (la primera de la lista)
        return cards.remove(0);
    }

    // Método para saber cuántas cartas quedan (útil para el futuro)
    public int getRemainingCards() {
        return cards.size();
    }
}