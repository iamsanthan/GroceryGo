package com.grocerygo.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class TimeWindow {
    private final LocalDateTime start, end;
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("EEE MMM d, h:mm a");

    public TimeWindow(LocalDateTime start, LocalDateTime end) {
        if (start.isAfter(end)) throw new IllegalArgumentException("start after end");
        this.start = start; this.end = end;
    }
    public LocalDateTime getStart() { return start; }
    public LocalDateTime getEnd()   { return end; }
    public boolean contains(LocalDateTime t) {
        return !t.isBefore(start) && !t.isAfter(end);
    }
    public String display() {
        return start.format(FMT) + " – " + end.toLocalTime().format(DateTimeFormatter.ofPattern("h:mm a"));
    }
}
