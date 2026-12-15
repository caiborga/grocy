package de.skit.grocy.lists.dto;

import java.util.List;
import java.util.UUID;

public record TodoGroupUpdate(String name, String note, List<UUID> itemIds, boolean remove) {
    public TodoGroupUpdate {
        name = name == null ? "" : name.strip();
        itemIds = itemIds == null ? List.of() : List.copyOf(itemIds);
        if (name.length() > 80 || (note != null && note.length() > 2000) || itemIds.size() > 2
                || (name.isEmpty() && (itemIds.isEmpty() || note != null || remove))
                || (remove && (!itemIds.isEmpty() || note != null))) {
            throw new IllegalArgumentException("Ungültige Gruppe");
        }
    }
}
