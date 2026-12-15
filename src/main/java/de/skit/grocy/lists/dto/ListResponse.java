package de.skit.grocy.lists.dto;

import java.util.UUID;
import java.util.Map;

public record ListResponse(
        UUID id,
        UUID householdId,
        String title,
        boolean archived,
        Stats stats,
        boolean isDefault,
        boolean todo,
        Map<String, String> groupNotes) {
}