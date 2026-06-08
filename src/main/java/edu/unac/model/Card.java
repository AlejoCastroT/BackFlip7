package edu.unac.model;

public class Card {
    private final String value;
    private final CardType type;
    private final int numericValue;

    public Card(String value, CardType type, int numericValue) {
        this.value = value;
        this.type = type;
        this.numericValue = numericValue;
    }

    public String getValue() { return value; }
    public CardType getType() { return type; }
    public int getNumericValue() { return numericValue; }
}