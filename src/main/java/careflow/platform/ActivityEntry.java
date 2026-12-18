package careflow.platform;

// Represents one item displayed in the Recent Activity feed.

import java.time.LocalDateTime;

public record ActivityEntry(
        LocalDateTime timestamp,
        String actor,
        String action,
        String details) {
}