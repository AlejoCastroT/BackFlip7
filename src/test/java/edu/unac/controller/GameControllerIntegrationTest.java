package edu.unac.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.unac.dto.CreateGameRequest;
import edu.unac.dto.GameActionRequest;
import edu.unac.exception.GlobalExceptionHandler;
import edu.unac.model.Card;
import edu.unac.model.CardType;
import edu.unac.model.Deck;
import edu.unac.model.Game;
import edu.unac.model.GameHistory;
import edu.unac.model.GameStatus;
import edu.unac.model.Player;
import edu.unac.model.PlayerRoundState;
import edu.unac.repository.GameHistoryRepository;
import edu.unac.repository.GameRepository;
import edu.unac.service.GameEngineService;
import edu.unac.service.ScoreCalculatorService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GameController.class)
@Import({
        GameRepository.class,
        GameEngineService.class,
        ScoreCalculatorService.class,
        GlobalExceptionHandler.class,
        TestDeckFactoryConfig.class
})
class GameControllerIntegrationTest {

    @Autowired
    private org.springframework.test.web.servlet.MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private TestDeckFactory deckFactory;

    @org.springframework.boot.test.mock.mockito.MockBean
    private GameHistoryRepository gameHistoryRepository;

    @BeforeEach
    void setUp() {
        stubDeck(new Card("0", CardType.NUMBER, 0));
        when(gameHistoryRepository.save(any(GameHistory.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void createGameReturnsJsonAndGameStateCanBeFetched() throws Exception {
        stubDeck(new Card("Congelar", CardType.FREEZE, 0));

        String gameId = createGame("Alice", "Bob");

        Game savedGame = gameRepository.findById(gameId).orElseThrow();
        assertEquals(GameStatus.IN_PROGRESS, savedGame.getStatus());

        mockMvc.perform(get("/api/games/{id}", gameId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gameId").value(gameId))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.isRoundFinished").value(false))
                .andExpect(jsonPath("$.currentPlayerName").value("Alice"))
                .andExpect(jsonPath("$.currentPlayerId").exists())
                .andExpect(jsonPath("$.players", hasSize(2)));
    }

    @Test
    void createGameRejectsTooFewPlayersWithValidationErrors() throws Exception {
        stubDeck(new Card("1", CardType.NUMBER, 1));

        mockMvc.perform(post("/api/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateGameRequest(List.of("Alice")))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.errors", hasSize(1)))
                .andExpect(jsonPath("$.errors[0]", containsString("At least 2 players are required")));
    }

    @Test
    void getGameStateReturnsNotFoundWithJsonBody() throws Exception {
        mockMvc.perform(get("/api/games/{id}", "missing-id"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.gameId").value("missing-id"))
                .andExpect(jsonPath("$.status").value("ERROR"))
                .andExpect(jsonPath("$.message").value("Game not found"));
    }

    @Test
    void getGameStateReturnsFinishedRoundInformationWhenRoundIsOver() throws Exception {
        String gameId = createGame("Alice", "Bob");
        Game game = gameRepository.findById(gameId).orElseThrow();
        for (Player player : game.getPlayers()) {
            player.stand();
        }
        game.getCurrentRound().markAsFinished();

        mockMvc.perform(get("/api/games/{id}", gameId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isRoundFinished").value(true))
                .andExpect(jsonPath("$.currentPlayerId").doesNotExist())
                .andExpect(jsonPath("$.currentPlayerName").doesNotExist());
    }

    @Test
    void getGameStateReturnsWaitingInformationWhenTheGameHasNotStartedYet() throws Exception {
        Game game = new Game();
        game.addPlayer(new Player("p1", "Alice"));
        game.addPlayer(new Player("p2", "Bob"));
        gameRepository.save(game);

        mockMvc.perform(get("/api/games/{id}", game.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("WAITING_FOR_PLAYERS"))
                .andExpect(jsonPath("$.isRoundFinished").value(true))
                .andExpect(jsonPath("$.currentPlayerId").doesNotExist())
                .andExpect(jsonPath("$.currentPlayerName").doesNotExist());
    }

    @Test
    void actionEndpointRejectsMissingRequiredFields() throws Exception {
        String gameId = createGame("Alice", "Bob");

        mockMvc.perform(post("/api/games/{id}/action", gameId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new GameActionRequest("", "", null))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.errors", hasSize(2)))
                .andExpect(jsonPath("$.errors", hasItem(containsString("playerId is required."))))
                .andExpect(jsonPath("$.errors", hasItem(containsString("action is required."))));
    }

    @Test
    void actionEndpointReturnsNotFoundWhenTheGameDoesNotExist() throws Exception {
        mockMvc.perform(post("/api/games/{id}/action", "missing-id")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new GameActionRequest("player", "HIT", null))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Game not found"));
    }

    @Test
    void actionEndpointRejectsUnknownPlayer() throws Exception {
        String gameId = createGame("Alice", "Bob");

        mockMvc.perform(post("/api/games/{id}/action", gameId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new GameActionRequest("missing", "HIT", null))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.message").value("Player not found"));
    }

    @Test
    void actionEndpointRejectsUnknownAction() throws Exception {
        String gameId = createGame("Alice", "Bob");
        Game game = gameRepository.findById(gameId).orElseThrow();
        String currentPlayerId = game.getCurrentRound().getCurrentPlayer().getId();

        mockMvc.perform(post("/api/games/{id}/action", gameId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new GameActionRequest(currentPlayerId, "DANCE", null))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid action."));
    }

    @Test
    void standActionUpdatesTheCurrentTurn() throws Exception {
        String gameId = createGame("Alice", "Bob");
        Game game = gameRepository.findById(gameId).orElseThrow();
        String currentPlayerId = game.getCurrentRound().getCurrentPlayer().getId();

        mockMvc.perform(post("/api/games/{id}/action", gameId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new GameActionRequest(currentPlayerId, "STAND", null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Action executed successfully"));

        Game updatedGame = gameRepository.findById(gameId).orElseThrow();
        assertEquals(PlayerRoundState.STANDING, updatedGame.getPlayers().get(0).getRoundState());
        assertEquals("Bob", updatedGame.getCurrentRound().getCurrentPlayer().getName());
    }

    @Test
    void actionEndpointReturnsServiceErrorsForInvalidTargetSelection() throws Exception {
        stubDeck(new Card("Congelar", CardType.FREEZE, 0));

        String gameId = createGame("Alice", "Bob");
        Game game = gameRepository.findById(gameId).orElseThrow();
        Player currentPlayer = game.getCurrentRound().getCurrentPlayer();

        mockMvc.perform(post("/api/games/{id}/action", gameId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new GameActionRequest(currentPlayer.getId(), "HIT", null))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/games/{id}/action", gameId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new GameActionRequest(currentPlayer.getId(), "APPLY_ACTION", "missing-target"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid target."));
    }

    @Test
    void applyActionWithAValidTargetCompletesSuccessfully() throws Exception {
        stubDeck(new Card("Congelar", CardType.FREEZE, 0));

        String gameId = createGame("Alice", "Bob");
        Game game = gameRepository.findById(gameId).orElseThrow();
        String currentPlayerId = game.getCurrentRound().getCurrentPlayer().getId();
        String targetId = game.getPlayers().get(1).getId();

        mockMvc.perform(post("/api/games/{id}/action", gameId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new GameActionRequest(currentPlayerId, "HIT", null))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/games/{id}/action", gameId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new GameActionRequest(currentPlayerId, "APPLY_ACTION", targetId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Action executed successfully"));

        Game updatedGame = gameRepository.findById(gameId).orElseThrow();
        assertEquals(PlayerRoundState.STANDING, updatedGame.getPlayers().get(1).getRoundState());
    }

    @Test
    void actionEndpointHandlesMalformedJsonBodies() throws Exception {
        mockMvc.perform(post("/api/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"playerNames\":[\"Alice\","))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Malformed JSON request"));
    }

    @Test
    void hitActionUpdatesGameStateThroughTheService() throws Exception {
        stubDeck(new Card("Congelar", CardType.FREEZE, 0));

        String gameId = createGame("Alice", "Bob");
        Game game = gameRepository.findById(gameId).orElseThrow();
        String currentPlayerId = game.getCurrentRound().getCurrentPlayer().getId();

        mockMvc.perform(post("/api/games/{id}/action", gameId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new GameActionRequest(currentPlayerId, "HIT", null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gameId").value(gameId))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.message").value("Action executed successfully"));

        Game updatedGame = gameRepository.findById(gameId).orElseThrow();
        assertEquals(PlayerRoundState.CHOOSING_TARGET, updatedGame.getPlayers().get(0).getRoundState());
        assertEquals(1, updatedGame.getPlayers().get(0).getCurrentHand().size());
    }

    @Test
    void forceWinReturnsNotFoundWhenGameDoesNotExist() throws Exception {
        mockMvc.perform(post("/api/games/{id}/force-win", "missing-id"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Game not found"));
    }

    @Test
    void forceWinMarksTheGameAsFinished() throws Exception {
        String gameId = createGame("Alice", "Bob");

        mockMvc.perform(post("/api/games/{id}/force-win", gameId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FINISHED"))
                .andExpect(jsonPath("$.message").value("Trampa activada! El jugador 1 ha ganado y la partida se guardo en la BD."));

        Game updatedGame = gameRepository.findById(gameId).orElseThrow();
        assertEquals(GameStatus.FINISHED, updatedGame.getStatus());
        assertEquals(250, updatedGame.getPlayers().get(0).getTotalScore());
    }

    @Test
    void nextRoundStartsAnotherRoundWhenGameIsNotOver() throws Exception {
        String gameId = createGame("Alice", "Bob");

        mockMvc.perform(post("/api/games/{id}/next-round", gameId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.message").value("New round started successfully"));

        Game updatedGame = gameRepository.findById(gameId).orElseThrow();
        assertEquals(2, updatedGame.getRoundCounter());
        assertEquals("Bob", updatedGame.getCurrentRound().getCurrentPlayer().getName());
    }

    @Test
    void nextRoundRejectsGamesThatAreAlreadyOver() throws Exception {
        String gameId = createGame("Alice", "Bob");
        Game game = gameRepository.findById(gameId).orElseThrow();
        game.getPlayers().get(0).addScore(200);

        mockMvc.perform(post("/api/games/{id}/next-round", gameId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The game is already over."));
    }

    @Test
    void nextRoundReturnsNotFoundWhenTheGameIsMissing() throws Exception {
        mockMvc.perform(post("/api/games/{id}/next-round", "missing-id"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Game not found"));
    }

    private String createGame(String... names) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateGameRequest(List.of(names)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gameId").exists())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.message").value("Game created and round started successfully!"))
                .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        return response.get("gameId").asText();
    }

    private void stubDeck(Card... cards) {
        deckFactory.setDeck(new Deck(List.of(cards)));
    }
}
