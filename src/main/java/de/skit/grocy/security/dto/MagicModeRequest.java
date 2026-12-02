package de.skit.grocy.security.dto;

import jakarta.validation.constraints.AssertTrue;

public record MagicModeRequest(Boolean enabled, Boolean magicCursorTrail, Boolean magicCheckFairy,
        Boolean magicCheckDust, Boolean magicBackground) {

    @AssertTrue
    public boolean isNonEmpty() {
        return enabled != null || magicCursorTrail != null || magicCheckFairy != null
                || magicCheckDust != null || magicBackground != null;
    }
}
