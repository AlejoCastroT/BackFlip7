package edu.unac.service;

import edu.unac.model.Card;
import edu.unac.model.CardType;
import edu.unac.model.Deck;
import edu.unac.model.DeckFactory;
import edu.unac.model.Game;
import edu.unac.model.GameHistory;
import edu.unac.model.GameStatus;
import edu.unac.model.Player;
import edu.unac.model.PlayerRoundState;
import edu.unac.repository.GameHistoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class GameEngineServiceTest {

    @Mock
    private GameHistoryRepository gameHistoryRepository;

    private final ScoreCalculatorService scoreCalculatorService = new ScoreCalculatorService();
    private GameEngineService gameEngineService;

    @BeforeEach
    void setUp() {
        gameEngineService = new GameEngineService(scoreCalculatorService, gameHistoryRepository);
    }

    @Test
    void playHitThrowsWhenItIsNotThePlayersTurn() {
        Game game = startedGame(new Deck(List.of(new Card("1", CardType.NUMBER, 1))));
        Player wrongPlayer = game.getPlayers().get(1);

        assertThrows(IllegalStateException.class, () -> gameEngineService.playHit(game, wrongPlayer));
        verifyNoInteractions(gameHistoryRepository);
    }

    @Test
    void playHitWithFreezeCardMovesPlayerToTargetingPhaseAndFreezesTarget() {
        Game game = startedGame(new Deck(List.of(new Card("Congelar", CardType.FREEZE, 0))));
        Player attacker = game.getPlayers().get(0);
        Player target = game.getPlayers().get(1);

        gameEngineService.playHit(game, attacker);

        assertEquals(PlayerRoundState.CHOOSING_TARGET, attacker.getRoundState());
        assertEquals(1, attacker.getCurrentHand().size());
        assertEquals(CardType.FREEZE, attacker.getCurrentHand().get(0).getType());

        gameEngineService.playTargetedAction(game, attacker, target.getId());

        assertEquals(PlayerRoundState.PLAYING, attacker.getRoundState());
        assertEquals(PlayerRoundState.STANDING, target.getRoundState());
        assertEquals(attacker.getId(), game.getCurrentRound().getCurrentPlayer().getId());
    }

    @Test
    void playHitAllowsSecondChanceToCancelDuplicateCard() {
        Game game = startedGame(new Deck(List.of(new Card("3", CardType.NUMBER, 3))));
        Player attacker = game.getPlayers().get(0);

        attacker.receiveCard(new Card("3", CardType.NUMBER, 3));
        attacker.receiveCard(new Card("Salva", CardType.SECOND_CHANCE, 0));

        gameEngineService.playHit(game, attacker);

        assertEquals(PlayerRoundState.PLAYING, attacker.getRoundState());
        assertEquals(1, attacker.getCurrentHand().size());
        assertEquals("3", attacker.getCurrentHand().get(0).getValue());
        assertEquals(game.getPlayers().get(1).getId(), game.getCurrentRound().getCurrentPlayer().getId());
        verifyNoInteractions(gameHistoryRepository);
    }

    @Test
    void playHitBustsWhenDuplicateCannotBeSaved() {
        Game game = startedGame(new Deck(List.of(new Card("3", CardType.NUMBER, 3))));
        Player attacker = game.getPlayers().get(0);

        attacker.receiveCard(new Card("3", CardType.NUMBER, 3));

        gameEngineService.playHit(game, attacker);

        assertEquals(PlayerRoundState.BUSTED, attacker.getRoundState());
        assertEquals(2, attacker.getCurrentHand().size());
        assertEquals(game.getPlayers().get(1).getId(), game.getCurrentRound().getCurrentPlayer().getId());
        verifyNoInteractions(gameHistoryRepository);
    }

    @Test
    void playHitEndsRoundImmediatelyWhenSevenDifferentCardsAreReached() {
        Game game = startedGame(new Deck(List.of(new Card("7", CardType.NUMBER, 7))));
        Player attacker = game.getPlayers().get(0);

        attacker.receiveCard(new Card("1", CardType.NUMBER, 1));
        attacker.receiveCard(new Card("2", CardType.NUMBER, 2));
        attacker.receiveCard(new Card("3", CardType.NUMBER, 3));
        attacker.receiveCard(new Card("4", CardType.NUMBER, 4));
        attacker.receiveCard(new Card("5", CardType.NUMBER, 5));
        attacker.receiveCard(new Card("6", CardType.NUMBER, 6));

        gameEngineService.playHit(game, attacker);

        assertTrue(game.getCurrentRound().isFinished());
        assertEquals(PlayerRoundState.STANDING, attacker.getRoundState());
        assertEquals(PlayerRoundState.STANDING, game.getPlayers().get(1).getRoundState());
        assertEquals(43, attacker.getTotalScore());

        ArgumentCaptor<GameHistory> historyCaptor = ArgumentCaptor.forClass(GameHistory.class);
        verify(gameHistoryRepository, times(1)).save(historyCaptor.capture());

        GameHistory savedHistory = historyCaptor.getValue();
        assertEquals(game.getId(), savedHistory.getGameId());
        assertEquals(2, savedHistory.getScores().size());
        assertEquals(1, savedHistory.getScores().get(0).getRoundNumber());
        assertEquals("Alice", savedHistory.getScores().get(0).getPlayerName());
        assertEquals(43, savedHistory.getScores().get(0).getScoreObtained());
        assertEquals("Bob", savedHistory.getScores().get(1).getPlayerName());
        assertEquals(0, savedHistory.getScores().get(1).getScoreObtained());
    }

    @Test
    void roundHistoryIsAppendedAcrossMultipleRounds() {
        DeckFactory deckFactory = queuedDeckFactory(
                new Deck(List.of(new Card("7", CardType.NUMBER, 7))),
                new Deck(List.of(new Card("1", CardType.NUMBER, 1)))
        );

        Game game = new Game();
        game.addPlayer(new Player("p1", "Alice"));
        game.addPlayer(new Player("p2", "Bob"));
        game.startGame(deckFactory);

        Player alice = game.getPlayers().get(0);
        Player bob = game.getPlayers().get(1);

        alice.receiveCard(new Card("1", CardType.NUMBER, 1));
        alice.receiveCard(new Card("2", CardType.NUMBER, 2));
        alice.receiveCard(new Card("3", CardType.NUMBER, 3));
        alice.receiveCard(new Card("4", CardType.NUMBER, 4));
        alice.receiveCard(new Card("5", CardType.NUMBER, 5));
        alice.receiveCard(new Card("6", CardType.NUMBER, 6));

        gameEngineService.playHit(game, alice);

        game.startNewRound(deckFactory);

        gameEngineService.playStand(game, bob);
        gameEngineService.playStand(game, alice);

        ArgumentCaptor<GameHistory> historyCaptor = ArgumentCaptor.forClass(GameHistory.class);
        verify(gameHistoryRepository, times(2)).save(historyCaptor.capture());

        GameHistory finalHistory = historyCaptor.getAllValues().get(1);
        assertEquals(4, finalHistory.getScores().size());
        assertEquals(43, finalHistory.getScores().get(0).getScoreObtained());
        assertEquals("Alice", finalHistory.getScores().get(0).getPlayerName());
        assertEquals(0, finalHistory.getScores().get(1).getScoreObtained());
        assertEquals("Bob", finalHistory.getScores().get(1).getPlayerName());
        assertEquals(0, finalHistory.getScores().get(2).getScoreObtained());
        assertEquals("Alice", finalHistory.getScores().get(2).getPlayerName());
        assertEquals(0, finalHistory.getScores().get(3).getScoreObtained());
        assertEquals("Bob", finalHistory.getScores().get(3).getPlayerName());
    }

    @Test
    void playTargetedActionThrowsWhenNotInTargetingPhase() {
        Game game = startedGame(new Deck(List.of(new Card("1", CardType.NUMBER, 1))));
        Player attacker = game.getPlayers().get(0);
        Player target = game.getPlayers().get(1);

        assertThrows(IllegalStateException.class,
                () -> gameEngineService.playTargetedAction(game, attacker, target.getId()));
    }

    @Test
    void playTargetedActionThrowsWhenItIsNotThePlayersTurn() {
        Game game = startedGame(new Deck(List.of(new Card("1", CardType.NUMBER, 1))));
        Player attacker = game.getPlayers().get(0);
        Player target = game.getPlayers().get(1);

        attacker.setRoundState(PlayerRoundState.CHOOSING_TARGET);
        game.getCurrentRound().moveToNextPlayer();

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> gameEngineService.playTargetedAction(game, attacker, target.getId()));

        assertEquals("Not your turn.", ex.getMessage());
    }

    @Test
    void playTargetedActionRejectsInvalidTargets() {
        Game game = startedGame(new Deck(List.of(new Card("1", CardType.NUMBER, 1))));
        Player attacker = game.getPlayers().get(0);

        attacker.setRoundState(PlayerRoundState.CHOOSING_TARGET);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> gameEngineService.playTargetedAction(game, attacker, "missing-target"));

        assertEquals("Invalid target.", ex.getMessage());
    }

    @Test
    void playTargetedActionFlipThreeCanForceCounterAttack() {
        Game game = startedGame(new Deck(List.of(
                new Card("Flip 3", CardType.FLIP_THREE, 0),
                new Card("Congelar", CardType.FREEZE, 0)
        )));
        Player attacker = game.getPlayers().get(0);
        Player target = game.getPlayers().get(1);

        gameEngineService.playHit(game, attacker);
        gameEngineService.playTargetedAction(game, attacker, target.getId());

        assertEquals(PlayerRoundState.PLAYING, attacker.getRoundState());
        assertEquals(PlayerRoundState.CHOOSING_TARGET, target.getRoundState());
        assertEquals(target.getId(), game.getCurrentRound().getCurrentPlayer().getId());
    }

    @Test
    void playTargetedActionFlipThreeRestoresStandingTargetWhenNoCounterAttackOccurs() {
        Game game = startedGame(new Deck(List.of(
                new Card("Flip 3", CardType.FLIP_THREE, 0),
                new Card("1", CardType.NUMBER, 1),
                new Card("2", CardType.NUMBER, 2),
                new Card("3", CardType.NUMBER, 3)
        )));
        Player attacker = game.getPlayers().get(0);
        Player target = game.getPlayers().get(1);

        target.stand();

        gameEngineService.playHit(game, attacker);
        gameEngineService.playTargetedAction(game, attacker, target.getId());

        assertEquals(PlayerRoundState.STANDING, target.getRoundState());
        assertEquals(attacker.getId(), game.getCurrentRound().getCurrentPlayer().getId());
        assertFalse(game.getCurrentRound().isFinished());
    }

    @Test
    void playTargetedActionFlipThreeBustsTargetWhenNoSecondChanceIsAvailable() {
        Game game = startedGame(new Deck(List.of(
                new Card("Flip 3", CardType.FLIP_THREE, 0),
                new Card("5", CardType.NUMBER, 5),
                new Card("6", CardType.NUMBER, 6),
                new Card("7", CardType.NUMBER, 7)
        )));
        Player attacker = game.getPlayers().get(0);
        Player target = game.getPlayers().get(1);

        target.receiveCard(new Card("5", CardType.NUMBER, 5));

        gameEngineService.playHit(game, attacker);
        gameEngineService.playTargetedAction(game, attacker, target.getId());

        assertEquals(PlayerRoundState.BUSTED, target.getRoundState());
        assertEquals(PlayerRoundState.PLAYING, attacker.getRoundState());
    }

    @Test
    void playTargetedActionFlipThreeEndsTheRoundWhenTargetReachesSevenDifferentCards() {
        Game game = startedGame(new Deck(List.of(
                new Card("Flip 3", CardType.FLIP_THREE, 0),
                new Card("7", CardType.NUMBER, 7),
                new Card("8", CardType.NUMBER, 8),
                new Card("9", CardType.NUMBER, 9)
        )));
        Player attacker = game.getPlayers().get(0);
        Player target = game.getPlayers().get(1);

        target.receiveCard(new Card("1", CardType.NUMBER, 1));
        target.receiveCard(new Card("2", CardType.NUMBER, 2));
        target.receiveCard(new Card("3", CardType.NUMBER, 3));
        target.receiveCard(new Card("4", CardType.NUMBER, 4));
        target.receiveCard(new Card("5", CardType.NUMBER, 5));
        target.receiveCard(new Card("6", CardType.NUMBER, 6));

        gameEngineService.playHit(game, attacker);
        gameEngineService.playTargetedAction(game, attacker, target.getId());

        assertTrue(game.getCurrentRound().isFinished());
        assertEquals(PlayerRoundState.STANDING, attacker.getRoundState());
        assertEquals(PlayerRoundState.STANDING, target.getRoundState());
    }

    @Test
    void playStandAdvancesToTheNextPlayer() {
        Game game = startedGame(new Deck(List.of(new Card("1", CardType.NUMBER, 1))));
        Player currentPlayer = game.getPlayers().get(0);
        Player nextPlayer = game.getPlayers().get(1);

        gameEngineService.playStand(game, currentPlayer);

        assertEquals(PlayerRoundState.STANDING, currentPlayer.getRoundState());
        assertEquals(nextPlayer.getId(), game.getCurrentRound().getCurrentPlayer().getId());
    }

    @Test
    void playStandSkipsStandingPlayersWhenAdvancingTheTurn() {
        Game game = new Game();
        game.addPlayer(new Player("p1", "Alice"));
        game.addPlayer(new Player("p2", "Bob"));
        game.addPlayer(new Player("p3", "Carol"));
        DeckFactory deckFactory = new DeckFactory() {
            @Override
            public Deck createStandardDeck() {
                return new Deck(List.of(new Card("1", CardType.NUMBER, 1)));
            }
        };
        game.startGame(deckFactory);

        Player firstPlayer = game.getPlayers().get(0);
        Player secondPlayer = game.getPlayers().get(1);
        Player thirdPlayer = game.getPlayers().get(2);
        secondPlayer.setRoundState(PlayerRoundState.CHOOSING_TARGET);
        thirdPlayer.stand();

        gameEngineService.playStand(game, firstPlayer);

        assertEquals(PlayerRoundState.STANDING, firstPlayer.getRoundState());
        assertEquals(PlayerRoundState.CHOOSING_TARGET, secondPlayer.getRoundState());
        assertEquals(PlayerRoundState.STANDING, thirdPlayer.getRoundState());
        assertEquals(firstPlayer.getId(), game.getCurrentRound().getCurrentPlayer().getId());
        assertFalse(game.getCurrentRound().isFinished());
    }

    @Test
    void forceWinDoesNothingWhenGameHasNoPlayers() {
        Game game = new Game();

        gameEngineService.forceWin(game);

        assertEquals(GameStatus.WAITING_FOR_PLAYERS, game.getStatus());
        verifyNoInteractions(gameHistoryRepository);
    }

    @Test
    void forceWinFinishesGameAndPersistsHistory() {
        Game game = startedGame(new Deck(List.of(new Card("1", CardType.NUMBER, 1))));
        Player winner = game.getPlayers().get(0);
        winner.addScore(195);

        gameEngineService.forceWin(game);

        assertEquals(GameStatus.FINISHED, game.getStatus());
        assertTrue(game.isGameOver());
        assertEquals("Alice", game.getWinner().getName());

        ArgumentCaptor<GameHistory> historyCaptor = ArgumentCaptor.forClass(GameHistory.class);
        verify(gameHistoryRepository, times(1)).save(historyCaptor.capture());

        GameHistory savedHistory = historyCaptor.getValue();
        assertEquals("Alice", savedHistory.getWinnerName());
        assertEquals(2, savedHistory.getScores().size());
        assertEquals(1, savedHistory.getScores().get(0).getRoundNumber());
        assertEquals(0, savedHistory.getScores().get(0).getScoreObtained());
    }

    private Game startedGame(Deck deck) {
        DeckFactory deckFactory = new DeckFactory() {
            @Override
            public Deck createStandardDeck() {
                return deck;
            }
        };

        Game game = new Game();
        game.addPlayer(new Player("p1", "Alice"));
        game.addPlayer(new Player("p2", "Bob"));
        game.startGame(deckFactory);
        return game;
    }

    private DeckFactory queuedDeckFactory(Deck... decks) {
        return new DeckFactory() {
            private int index;

            @Override
            public Deck createStandardDeck() {
                return decks[index++];
            }
        };
    }
}
