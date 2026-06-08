package edu.unac.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateGameRequest(
        @NotNull(message = "playerNames is required.")
        @Size(min = 2, message = "At least 2 players are required to start Flip7.")
        List<@NotBlank(message = "Player names cannot be blank.") String> playerNames
) {
}
