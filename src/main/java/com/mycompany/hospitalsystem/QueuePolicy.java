package com.mycompany.hospitalsystem;

import java.util.List;

public interface QueuePolicy {

    QueueEntry selectNext(List<QueueEntry> entries);
}