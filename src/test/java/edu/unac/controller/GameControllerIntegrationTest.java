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
