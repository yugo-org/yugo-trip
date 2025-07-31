package com.yugo.trip.util;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class TimeUtils {
    private static final ZoneId NPT = ZoneId.of("Asia/Kathmandu");

    public static String convertToNptTimeRange(Instant start, Instant end) {
        DateTimeFormatter timeFormat = DateTimeFormatter.ofPattern("HH:mm")
                .withZone(NPT);
        return timeFormat.format(start) + "-" + timeFormat.format(end) + " NPT";
    }
}
