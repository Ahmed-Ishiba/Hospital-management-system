/*
 * Priority.java - queue priority levels with their ordering rank.
 * A lower rank is served first (EMERGENCY before URGENT before NORMAL).
 */
package careflow.domain.care;

public enum Priority {
    EMERGENCY(0),
    URGENT(1),
    NORMAL(2);

    private final int rank;

    Priority(int rank) {
        this.rank = rank;
    }

    public int rank() {
        return rank;
    }
}