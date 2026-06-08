package edu.unac.model;

import org.springframework.stereotype.Component;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Component
public class DeckFactory {
    public Deck createStandardDeck() {
        List<Card> cards = new ArrayList<>();

        // 1. Cartas Numéricas (79 cartas)
        cards.add(new Card("0", CardType.NUMBER, 0)); // El único cero
        for (int i = 1; i <= 12; i++) {
            for (int j = 0; j < i; j++) {
                cards.add(new Card(String.valueOf(i), CardType.NUMBER, i));
            }
        }

        // 2. Cartas de Acción Oficiales (9 cartas)
        for (int i = 0; i < 3; i++) {
            cards.add(new Card("Salva", CardType.SECOND_CHANCE, 0));
            cards.add(new Card("Congelar", CardType.FREEZE, 0));
            cards.add(new Card("Flip 3", CardType.FLIP_THREE, 0));
        }

        // 3. Modificadores de Puntaje Exactos (6 cartas)
        cards.add(new Card("+10", CardType.PLUS_POINTS, 10));
        cards.add(new Card("+8", CardType.PLUS_POINTS, 8));
        cards.add(new Card("+6", CardType.PLUS_POINTS, 6));
        cards.add(new Card("+4", CardType.PLUS_POINTS, 4));
        cards.add(new Card("+2", CardType.PLUS_POINTS, 2));
        cards.add(new Card("x2", CardType.MULTIPLIER, 2));

        Collections.shuffle(cards);
        return new Deck(cards);
    }
}