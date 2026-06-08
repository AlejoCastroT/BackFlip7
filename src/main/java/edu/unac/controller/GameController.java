package edu.unac.controller;

import edu.unac.dto.CreateGameRequest;
import edu.unac.dto.GameActionRequest;
import edu.unac.dto.GameResponse;
import edu.unac.dto.GameStateResponse;
import edu.unac.model.DeckFactory;
import edu.unac.model.Game;
import edu.unac.model.Player;
import edu.unac.repository.GameRepository;
import edu.unac.service.GameEngineService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/games")
@CrossOrigin(origins = "*")
public class GameController {

    private final GameRepository gameRepository;
    private final DeckFactory deckFactory;
    private final GameEngineService gameEngine;

    public GameController(GameRepository gameRepository, GameEngineService gameEngine, DeckFactory deckFactory) {
        this.gameRepository = gameRepository;
        this.gameEngine = gameEngine;
        this.deckFactory = deckFactory;
    }

    @PostMapping
    public ResponseEntity<GameResponse> createGame(@Valid @RequestBody CreateGameRequest request) {
        Game newGame = new Game();
        for (String name : request.playerNames()) {
            newGame.addPlayer(new Player(java.util.UUID.randomUUID().toString(), name));
        }

        newGame.startGame(deckFactory);
        gameRepository.save(newGame);

        return ResponseEntity.ok(
                new GameResponse(newGame.getId(), newGame.getStatus().name(), "Game created and round started successfully!")
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getGameState(@PathVariable String id) {
        Game game = gameRepository.findById(id).orElse(null);
        if (game == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new GameResponse(id, "ERROR", "Game not found"));
        }

        String currentPlayerId = null;
        String currentPlayerName = null;
        boolean isRoundFinished = true;

        if (game.getCurrentRound() != null) {
            isRoundFinished = game.getCurrentRound().isFinished();
            if (!isRoundFinished) {
                currentPlayerId = game.getCurrentRound().getCurrentPlayer().getId();
                currentPlayerName = game.getCurrentRound().getCurrentPlayer().getName();
            }
        }

        GameStateResponse response = new GameStateResponse(
                game.getId(),
                game.getStatus().name(),
                isRoundFinished,
                currentPlayerId,
                currentPlayerName,
                game.getPlayers()
        );

        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/action")
    public ResponseEntity<?> playAction(
            @PathVariable String id,
            @Valid @RequestBody GameActionRequest request) {

        Game game = gameRepository.findById(id).orElse(null);
        if (game == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new GameResponse(id, "ERROR", "Game not found"));
        }

        Player player = game.getPlayers().stream()
                .filter(p -> p.getId().equals(request.playerId()))
                .findFirst()
                .orElse(null);

        if (player == null) {
            return ResponseEntity.badRequest().body(new GameResponse(id, game.getStatus().name(), "Player not found"));
        }

        try {
            if ("HIT".equalsIgnoreCase(request.action())) {
                gameEngine.playHit(game, player);
            } else if ("STAND".equalsIgnoreCase(request.action())) {
                gameEngine.playStand(game, player);
            } else if ("APPLY_ACTION".equalsIgnoreCase(request.action())) {
                gameEngine.playTargetedAction(game, player, request.targetId());
            } else {
                return ResponseEntity.badRequest().body(new GameResponse(id, game.getStatus().name(), "Invalid action."));
            }
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(new GameResponse(id, game.getStatus().name(), e.getMessage()));
        }

        gameRepository.save(game);

        return ResponseEntity.ok(new GameResponse(id, game.getStatus().name(), "Action executed successfully"));
    }

    @PostMapping("/{id}/force-win")
    public ResponseEntity<?> forceWin(@PathVariable String id) {
        Game game = gameRepository.findById(id).orElse(null);
        if (game == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new GameResponse(id, "ERROR", "Game not found"));
        }

        gameEngine.forceWin(game);
        gameRepository.save(game);

        return ResponseEntity.ok(new GameResponse(
                id,
                game.getStatus().name(),
                "Trampa activada! El jugador 1 ha ganado y la partida se guardo en la BD."
        ));
    }

    @PostMapping("/{id}/next-round")
    public ResponseEntity<?> startNextRound(@PathVariable String id) {
        Game game = gameRepository.findById(id).orElse(null);
        if (game == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new GameResponse(id, "ERROR", "Game not found"));
        }

        if (game.isGameOver()) {
            return ResponseEntity.badRequest().body(new GameResponse(id, game.getStatus().name(), "The game is already over."));
        }

        game.startNewRound(deckFactory);
        gameRepository.save(game);

        return ResponseEntity.ok(new GameResponse(id, game.getStatus().name(), "New round started successfully"));
    }
}
