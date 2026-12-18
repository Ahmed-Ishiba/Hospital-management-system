/*
 * PriorityThenArrivalPolicy.java - default QueuePriorityPolicy implementation.
 * Keeps only WAITING entries and orders them by priority rank, then by arrival sequence
 * so earlier arrivals win ties at the same priority.
 */
package careflow.domain.care;

import java.util.ArrayList;
import java.util.List;

public class PriorityThenArrivalPolicy implements QueuePriorityPolicy
{
    @Override
    public List<QueueEntry> order(List<QueueEntry> waiting)
    {
        if (waiting == null)
        {
            throw new IllegalArgumentException("waiting list must not be null");
        }

        List<QueueEntry> filtered = new ArrayList<>();
        for (QueueEntry entry : waiting)
        {
            if (entry != null && entry.isWaiting())
            {
                filtered.add(entry);
            }
        }
        // arrange according to higher priority then according to arrival sequence
        filtered.sort((a, b) -> {
            int priorityDiff = Integer.compare(a.getPriority().rank(), b.getPriority().rank());
            if (priorityDiff != 0)
            {
                return priorityDiff;
            }
            return Long.compare(a.getArrivalSeq(), b.getArrivalSeq());
        });

        return filtered;
    }
}