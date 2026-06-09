package edu.unac.service;

import edu.unac.model.*;
import edu.unac.repository.GameHistoryRepository;
import org.springframework.stereotype.Service;

@Service
public class GameEngineService {

    private final ScoreCalculatorService scoreCalculator;
    private final GameHistoryRepository gameHistoryRepository;

    public GameEngineService(ScoreCalculatorService scoreCalculator, GameHistoryRepository gameHistoryRepository) {
        this.scoreCalculator = scoreCalculator;
        this.gameHistoryRepository = gameHistoryRepository;
    }

    public void playHit(Game game, Player player) {
        Round currentRound = game.getCurrentRound();

        if (currentRound.isFinished() || !currentRound.getCurrentPlayer().getId().equals(player.getId())) {
            throw new IllegalStateException("Invalid turn or game is paused.");
        }

        Card drawnCard = currentRound.getDeck().draw();
        player.receiveCard(drawnCard);

        if (scoreCalculator.hasDuplicate(player.getCurrentHand())) {
            if (!player.triggerSecondChance()) player.bust();
        } else if (scoreCalculator.hasReachedSevenDifferentCards(player.getCurrentHand())) {
            endRoundImmediately(game);
            checkRoundCompletionOrNextTurn(game);
            return;
        }

        if (player.getRoundState() == PlayerRoundState.PLAYING) {
            // 🔥 CORRECCIÓN: Ahora puedes atacar a cualquiera que NO esté BUSTED (Incluye a los STANDING)
            boolean hasValidTargets = game.getPlayers().stream()
                    .anyMatch(p -> !p.getId().equals(player.getId()) && p.getRoundState() != PlayerRoundState.BUSTED);

            if (hasValidTargets && (drawnCard.getType() == CardType.FREEZE || drawnCard.getType() == CardType.FLIP_THREE)) {
                player.setRoundState(PlayerRoundState.CHOOSING_TARGET);
                return;
            }
        }

        checkRoundCompletionOrNextTurn(game);
    }

    public void playTargetedAction(Game game, Player player, String targetId) {
        if (player.getRoundState() != PlayerRoundState.CHOOSING_TARGET) throw new IllegalStateException("Not in targeting phase.");
        if (!game.getCurrentRound().getCurrentPlayer().getId().equals(player.getId())) throw new IllegalStateException("Not your turn.");

        Player target = game.getPlayers().stream().filter(p -> p.getId().equals(targetId)).findFirst().orElse(null);

        // 🔥 CORRECCIÓN: El ataque solo falla si intentas pegarle a alguien que ya explotó (BUSTED)
        if (target == null || target.getRoundState() == PlayerRoundState.BUSTED) throw new IllegalStateException("Invalid target.");

        Card lastCard = player.getCurrentHand().get(player.getCurrentHand().size() - 1);
        player.setRoundState(PlayerRoundState.PLAYING);

        if (lastCard.getType() == CardType.FREEZE) {
            target.stand();
        } else if (lastCard.getType() == CardType.FLIP_THREE) {

            // Si la víctima estaba plantada, la "despertamos" temporalmente para el ataque
            boolean wasStanding = (target.getRoundState() == PlayerRoundState.STANDING);
            if (wasStanding) target.setRoundState(PlayerRoundState.PLAYING);

            boolean counterAttack = executeFlipThreeRaid(game, target);

            if (counterAttack) {
                Round currentRound = game.getCurrentRound();
                currentRound.moveToPlayer(target);
                return;
            } else {
                // Si sobrevivió a las 3 cartas y no contraatacó, la volvemos a dejar plantada
                if (wasStanding && target.getRoundState() == PlayerRoundState.PLAYING) {
                    target.stand();
                }
            }
        }

        checkRoundCompletionOrNextTurn(game);
    }

    private boolean executeFlipThreeRaid(Game game, Player target) {
        Round currentRound = game.getCurrentRound();
        for (int i = 0; i < 3; i++) {
            if (target.getRoundState() != PlayerRoundState.PLAYING) return false;

            Card drawnCard = currentRound.getDeck().draw();
            target.receiveCard(drawnCard);

            if (scoreCalculator.hasDuplicate(target.getCurrentHand())) {
                if (!target.triggerSecondChance()) {
                    target.bust();
                    return false;
                }
            } else if (scoreCalculator.hasReachedSevenDifferentCards(target.getCurrentHand())) {
                endRoundImmediately(game);
                return false;
            }

            if (target.getRoundState() == PlayerRoundState.PLAYING) {
                boolean hasValidTargets = game.getPlayers().stream()
                        .anyMatch(p -> !p.getId().equals(target.getId()) && p.getRoundState() != PlayerRoundState.BUSTED);

                if (hasValidTargets && (drawnCard.getType() == CardType.FREEZE || drawnCard.getType() == CardType.FLIP_THREE)) {
                    target.setRoundState(PlayerRoundState.CHOOSING_TARGET);
                    return true;
                }
            }
        }
        return false;
    }

    public void playStand(Game game, Player player) {
        if (game.getCurrentRound().getCurrentPlayer().getId().equals(player.getId())) {
            player.stand();
            checkRoundCompletionOrNextTurn(game);
        }
    }

    private void endRoundImmediately(Game game) {
        for (Player p : game.getPlayers()) {
            if (p.getRoundState() == PlayerRoundState.PLAYING || p.getRoundState() == PlayerRoundState.CHOOSING_TARGET) {
                p.stand();
            }
        }
    }

    private void checkRoundCompletionOrNextTurn(Game game) {
        Round currentRound = game.getCurrentRound();
        if (currentRound.getCurrentPlayer().getRoundState() == PlayerRoundState.CHOOSING_TARGET) return;

        boolean allFinished = game.getPlayers().stream()
                .noneMatch(p -> p.getRoundState() == PlayerRoundState.PLAYING || p.getRoundState() == PlayerRoundState.CHOOSING_TARGET);

        if (!allFinished) {
            int emergencyBreak = 0;
            do {
                currentRound.moveToNextPlayer();
                emergencyBreak++;
            } while (currentRound.getCurrentPlayer().getRoundState() != PlayerRoundState.PLAYING
                    && emergencyBreak < game.getPlayers().size() * 2);
        } else {
            if (!currentRound.isFinished()) {
                currentRound.markAsFinished();
                GameHistory history = getOrCreateHistory(game);
                for (Player p : game.getPlayers()) {
                    int roundScore = (p.getRoundState() == PlayerRoundState.STANDING)
                            ? scoreCalculator.calculateScore(p.getCurrentHand())
                            : 0;
                    p.addScore(roundScore);
                    history.addScoreRecord(new RoundScoreRecord(game.getRoundCounter(), p.getName(), roundScore));
                }
                if (game.isGameOver()) {
                    game.finishGame();
                    history.setWinnerName(game.getWinner().getName());
                }
                gameHistoryRepository.save(history);
            }
        }
    }

    private GameHistory getOrCreateHistory(Game game) {
        if (game.getHistory() == null) {
            game.setHistory(new GameHistory(game.getId(), "UNDETERMINED"));
        }
        return game.getHistory();
    }

    public void forceWin(Game game) {
        if (game.getPlayers().isEmpty()) return;
        game.getPlayers().get(0).addScore(250);
        game.getPlayers().forEach(p -> { if(p.getRoundState() == PlayerRoundState.PLAYING) p.stand(); });
        checkRoundCompletionOrNextTurn(game);
    }
}
