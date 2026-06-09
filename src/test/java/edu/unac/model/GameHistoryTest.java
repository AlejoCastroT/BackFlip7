package edu.unac.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameHistoryTest {

    @Test
    void addScoreRecordSetsTheBackReferenceAndKeepsTheScoresList() {
        GameHistory history = new GameHistory("game-1", "Alice");
        RoundScoreRecord record = new RoundScoreRecord(2, "Bob", 12);

        history.addScoreRecord(record);

        assertEquals("game-1", history.getGameId());
        assertEquals("Alice", history.getWinnerName());
        assertTrue(history.getCreatedAt().isBefore(LocalDateTime.now().plusSeconds(1)));
        assertEquals(1, history.getScores().size());
        assertSame(history, record.getGameHistory());
    }

    @Test
    void settersAndDefaultConstructorWorkForBothEntities() {
        GameHistory history = new GameHistory();
        history.setGameId("game-2");
        history.setWinnerName("Carol");
        LocalDateTime createdAt = LocalDateTime.now().minusMinutes(1);
        history.setCreatedAt(createdAt);
        history.setScores(new ArrayList<>());

        RoundScoreRecord record = new RoundScoreRecord();
        record.setRoundNumber(3);
        record.setPlayerName("Dave");
        record.setScoreObtained(24);
        record.setGameHistory(history);

        assertEquals("game-2", history.getGameId());
        assertEquals("Carol", history.getWinnerName());
        assertEquals(createdAt, history.getCreatedAt());
        assertEquals(0, history.getScores().size());

        assertNull(record.getId());
        assertEquals(3, record.getRoundNumber());
        assertEquals("Dave", record.getPlayerName());
        assertEquals(24, record.getScoreObtained());
        assertSame(history, record.getGameHistory());
    }
}
