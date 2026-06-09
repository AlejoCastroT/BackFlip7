package edu.unac.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerTest {

    @Test
    void receiveCardAndHandCopyAreIndependent() {
        Player player = new Player("p1", "Alice");
        Card card = new Card("5", CardType.NUMBER, 5);

        player.receiveCard(card);

        List<Card> handCopy = player.getCurrentHand();
        handCopy.add(new Card("6", CardType.NUMBER, 6));

        assertEquals(1, player.getCurrentHand().size());
        assertEquals("5", player.getCurrentHand().get(0).getValue());
    }

    @Test
    void triggerSecondChanceRemovesTheSalvaAndDuplicateCard() {
        Player player = new Player("p1", "Alice");
        player.receiveCard(new Card("3", CardType.NUMBER, 3));
        player.receiveCard(new Card("Salva", CardType.SECOND_CHANCE, 0));
        player.receiveCard(new Card("3", CardType.NUMBER, 3));

        assertTrue(player.triggerSecondChance());
        assertEquals(1, player.getCurrentHand().size());
        assertEquals("3", player.getCurrentHand().get(0).getValue());
    }

    @Test
    void triggerSecondChanceReturnsFalseWhenNoSalvaExists() {
        Player player = new Player("p1", "Alice");
        player.receiveCard(new Card("3", CardType.NUMBER, 3));
        player.receiveCard(new Card("3", CardType.NUMBER, 3));

        assertFalse(player.triggerSecondChance());
        assertEquals(2, player.getCurrentHand().size());
    }

    @Test
    void removeLastCardDoesNothingWhenTheHandIsEmpty() {
        Player player = new Player("p1", "Alice");

        player.removeLastCard();

        assertTrue(player.getCurrentHand().isEmpty());
    }

    @Test
    void resetRoundAndStateMutatorsWorkAsExpected() {
        Player player = new Player("p1", "Alice");
        player.receiveCard(new Card("1", CardType.NUMBER, 1));
        player.addScore(12);

        player.stand();
        assertEquals(PlayerRoundState.STANDING, player.getRoundState());

        player.bust();
        assertEquals(PlayerRoundState.BUSTED, player.getRoundState());

        player.setRoundState(PlayerRoundState.CHOOSING_TARGET);
        assertEquals(PlayerRoundState.CHOOSING_TARGET, player.getRoundState());

        player.resetRound();
        assertEquals(PlayerRoundState.PLAYING, player.getRoundState());
        assertEquals(0, player.getCurrentHand().size());
        assertEquals(12, player.getTotalScore());
    }
}
