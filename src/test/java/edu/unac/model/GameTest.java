package edu.unac.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GameTest {

    @Test
    void startGameRequiresAtLeastTwoPlayers() {
        Game game = new Game();
        game.addPlayer(new Player("p1", "Alice"));

        assertThrows(IllegalStateException.class, () -> game.startGame(deckFactory(new Deck(List.of(new Card("1", CardType.NUMBER, 1))))));
    }

    @Test
    void addPlayerIsRejectedOnceTheGameHasStarted() {
        Game game = startedGame(new Deck(List.of(new Card("1", CardType.NUMBER, 1))));

        assertThrows(IllegalStateException.class, () -> game.addPlayer(new Player("p3", "Carol")));
    }

    @Test
    void startNewRoundRotatesTheStartingPlayerAndIncrementsTheCounter() {
        Game game = startedGame(new Deck(List.of(new Card("1", CardType.NUMBER, 1))));

        game.startNewRound(deckFactory(new Deck(List.of(new Card("2", CardType.NUMBER, 2)))));

        assertEquals(2, game.getRoundCounter());
        assertEquals("Bob", game.getCurrentRound().getCurrentPlayer().getName());
    }

    @Test
    void startNewRoundFinishesTheGameIfAPlayerHasAlreadyWon() {
        Game game = startedGame(new Deck(List.of(new Card("1", CardType.NUMBER, 1))));
        Round before = game.getCurrentRound();
        game.getPlayers().get(0).addScore(200);

        game.startNewRound(deckFactory(new Deck(List.of(new Card("2", CardType.NUMBER, 2)))));

        assertEquals(GameStatus.FINISHED, game.getStatus());
        assertEquals(1, game.getRoundCounter());
        assertSame(before, game.getCurrentRound());
    }

    @Test
    void getWinnerReturnsNullBeforeAnyoneWinsAndTheHighestScoreAfterwards() {
        Game game = startedGame(new Deck(List.of(new Card("1", CardType.NUMBER, 1))));

        assertNull(game.getWinner());

        game.getPlayers().get(0).addScore(210);
        game.getPlayers().get(1).addScore(180);

        assertEquals("Alice", game.getWinner().getName());

        game.finishGame();
        assertEquals(GameStatus.FINISHED, game.getStatus());
    }

    @Test
    void getPlayersReturnsACopyOfTheInternalList() {
        Game game = startedGame(new Deck(List.of(new Card("1", CardType.NUMBER, 1))));

        List<Player> players = game.getPlayers();
        players.clear();

        assertEquals(2, game.getPlayers().size());
    }

    private Game startedGame(Deck deck) {
        Game game = new Game();
        game.addPlayer(new Player("p1", "Alice"));
        game.addPlayer(new Player("p2", "Bob"));
        game.startGame(deckFactory(deck));
        return game;
    }

    private DeckFactory deckFactory(Deck deck) {
        return new DeckFactory() {
            @Override
            public Deck createStandardDeck() {
                return deck;
            }
        };
    }
}
