package edu.unac.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoundTest {

    @Test
    void constructorResetsPlayersAndKeepsTheProvidedDeck() {
        Player alice = new Player("p1", "Alice");
        Player bob = new Player("p2", "Bob");
        alice.receiveCard(new Card("1", CardType.NUMBER, 1));
        bob.receiveCard(new Card("2", CardType.NUMBER, 2));
        alice.stand();
        bob.bust();

        Deck deck = new Deck(List.of(new Card("3", CardType.NUMBER, 3)));
        Round round = new Round(deck, List.of(alice, bob), 1);

        assertSame(deck, round.getDeck());
        assertEquals("Bob", round.getCurrentPlayer().getName());
        assertEquals(PlayerRoundState.PLAYING, alice.getRoundState());
        assertEquals(PlayerRoundState.PLAYING, bob.getRoundState());
        assertEquals(0, alice.getCurrentHand().size());
        assertEquals(0, bob.getCurrentHand().size());
        assertFalse(round.isFinished());
    }

    @Test
    void moveToNextPlayerSkipsInactivePlayers() {
        Player alice = new Player("p1", "Alice");
        Player bob = new Player("p2", "Bob");
        Player carol = new Player("p3", "Carol");

        Round round = new Round(
                new Deck(List.of(new Card("3", CardType.NUMBER, 3))),
                List.of(alice, bob, carol),
                0
        );

        bob.stand();

        round.moveToNextPlayer();

        assertEquals("Carol", round.getCurrentPlayer().getName());
        assertFalse(round.isFinished());
    }

    @Test
    void moveToNextPlayerMarksTheRoundFinishedWhenNobodyIsActive() {
        Player alice = new Player("p1", "Alice");
        Player bob = new Player("p2", "Bob");

        Round round = new Round(
                new Deck(List.of(new Card("3", CardType.NUMBER, 3))),
                List.of(alice, bob),
                0
        );

        alice.stand();
        bob.bust();

        round.moveToNextPlayer();

        assertTrue(round.isFinished());
    }

    @Test
    void moveToPlayerThrowsWhenThePlayerIsNotPartOfTheRound() {
        Player alice = new Player("p1", "Alice");
        Player bob = new Player("p2", "Bob");

        Round round = new Round(
                new Deck(List.of(new Card("3", CardType.NUMBER, 3))),
                List.of(alice, bob),
                0
        );

        assertThrows(IllegalArgumentException.class,
                () -> round.moveToPlayer(new Player("p3", "Carol")));
    }
}
