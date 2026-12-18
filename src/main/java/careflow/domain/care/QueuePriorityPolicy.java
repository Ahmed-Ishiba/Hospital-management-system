/*
 * QueuePriorityPolicy.java - strategy contract that orders waiting queue entries.
 * QueueService asks the injected policy for the calling order, so the rule can be swapped.
 */
package careflow.domain.care;

import java.util.List;

@FunctionalInterface
public interface QueuePriorityPolicy {
    List<QueueEntry> order(List<QueueEntry> waiting);
}
