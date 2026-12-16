package com.mycompany.hospitalsystem;

import java.util.List;

public class PriorityPolicy implements QueuePolicy {

    @Override
    public QueueEntry selectNext(List<QueueEntry> entries) {

        if (entries == null)
            throw new IllegalArgumentException("Queue can't be null");

        // First, look for a waiting priority patient
        for (QueueEntry entry : entries) {

            if (entry.getStatus() == QueueStatus.WAITING &&
                entry.getPriority() == Priority.PRIORITY) {

                return entry;
            }
        }

        // If no priority patient exists, look for a normal patient
        for (QueueEntry entry : entries) {

            if (entry.getStatus() == QueueStatus.WAITING &&
                entry.getPriority() == Priority.NORMAL) {

                return entry;
            }
        }

        return null;
    }
}