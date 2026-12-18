/*
 * QueueStatus.java - lifecycle states of a queue entry.
 * WAITING -> CALLED -> SERVED, with NO_SHOW as an exit when a patient does not answer.
 */
package careflow.domain.care;

public enum QueueStatus {
    WAITING,
    CALLED,
    SERVED,
    NO_SHOW
}