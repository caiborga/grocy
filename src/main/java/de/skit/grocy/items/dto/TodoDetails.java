package de.skit.grocy.items.dto;

import java.time.LocalDateTime;

public record TodoDetails(Priority priority, String groupName, LocalDateTime dueAt) {
    public enum Priority { HIGH, NORMAL, LOW }

    public TodoDetails {
        if (priority == null) priority = Priority.NORMAL;
        if (groupName != null) {
            groupName = groupName.strip();
            if (groupName.isEmpty()) groupName = null;
            else if (groupName.length() > 80) throw new IllegalArgumentException("Group name too long");
        }
    }
}
