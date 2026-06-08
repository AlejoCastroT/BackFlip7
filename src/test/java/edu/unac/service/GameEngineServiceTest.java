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
    void playStandAdvancesToTheNextPlayer() {
        Game game = startedGame(new Deck(List.of(new Card("1", CardType.NUMBER, 1))));
        Player currentPlayer = game.getPlayers().get(0);
        Player nextPlayer = game.getPlayers().get(1);

        gameEngineService.playStand(game, currentPlayer);

        assertEquals(PlayerRoundState.STANDING, currentPlayer.getRoundState());
        assertEquals(nextPlayer.getId(), game.getCurrentRound().getCurrentPlayer().getId());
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
}
