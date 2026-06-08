package edu.unac.model;

import java.util.ArrayList;
import java.util.List;

public class Player {
    private final String id;
    private final String name;
    private int totalScore;
    private List<Card> currentHand;
    private PlayerRoundState roundState;

    public Player(String id, String name) {
        this.id = id;
        this.name = name;
        this.totalScore = 0;
        this.currentHand = new ArrayList<>();
        this.roundState = PlayerRoundState.PLAYING;
    }

    public void receiveCard(Card card) {
        currentHand.add(card);
    }

    public void removeLastCard() {
        if (!currentHand.isEmpty()) {
            currentHand.remove(currentHand.size() - 1);
        }
    }

    // 🔥 ¡MÉTODO MAESTRO DEFECTO CERO!
    // Busca la carta física de Salva, la elimina de la pantalla y elimina el número repetido
    public boolean triggerSecondChance() {
        Card salvaCard = currentHand.stream()
                .filter(c -> c.getType() == CardType.SECOND_CHANCE)
                .findFirst()
                .orElse(null);

        if (salvaCard != null) {
            currentHand.remove(salvaCard); // Hace que la carta se vaya de la interfaz en React
            removeLastCard(); // Elimina el número duplicado que te iba a hacer perder
            return true; // Salvado con éxito
        }
        return false; // No tenías salvavidas en la mano
    }

    public void resetRound() {
        this.currentHand.clear();
        this.roundState = PlayerRoundState.PLAYING;
    }

    public void bust() { this.roundState = PlayerRoundState.BUSTED; }
    public void stand() { this.roundState = PlayerRoundState.STANDING; }
    public void addScore(int points) { this.totalScore += points; }
    public void setRoundState(PlayerRoundState state) { this.roundState = state; }

    public String getId() { return id; }
    public String getName() { return name; }
    public int getTotalScore() { return totalScore; }
    public List<Card> getCurrentHand() { return new ArrayList<>(currentHand); }
    public PlayerRoundState getRoundState() { return roundState; }
}