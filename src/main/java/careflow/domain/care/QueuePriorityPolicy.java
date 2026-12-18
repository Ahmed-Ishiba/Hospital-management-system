package careflow.domain.care;

import java.util.List;

@FunctionalInterface
public interface QueuePriorityPolicy {
    List<QueueEntry> order(List<QueueEntry> waiting);
}
