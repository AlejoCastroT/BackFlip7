package edu.unac.dto;

import jakarta.validation.constraints.NotBlank;

public record GameActionRequest(
        @NotBlank(message = "playerId is required.")
        String playerId,

        @NotBlank(message = "action is required.")
        String action,

        String targetId
) {
}
