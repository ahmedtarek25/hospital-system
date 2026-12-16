package com.mycompany.hospitalsystem;

import java.util.List;

public class FifoPolicy implements QueuePolicy {

    @Override
    public QueueEntry selectNext(List<QueueEntry> entries) {

        if (entries == null)
            throw new IllegalArgumentException("Queue can't be null");

        for (QueueEntry entry : entries) {

            if (entry.getStatus() == QueueStatus.WAITING)
                return entry;
        }

        return null;
    }
}
