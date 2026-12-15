package de.skit.grocy.security.dto;

import jakarta.validation.constraints.AssertTrue;

public record MagicModeRequest(Boolean enabled, Boolean magicCursorTrail, Boolean magicCheckFairy,
        Boolean magicCheckDust, Boolean magicBackground,
        @jakarta.validation.constraints.Min(5) @jakarta.validation.constraints.Max(100) Integer magicBackgroundIntensity) {

    @AssertTrue
    public boolean isNonEmpty() {
        return enabled != null || magicCursorTrail != null || magicCheckFairy != null
                || magicCheckDust != null || magicBackground != null || magicBackgroundIntensity != null;
    }
}
