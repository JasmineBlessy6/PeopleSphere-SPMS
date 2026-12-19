package com.peoplesphere.spms.util;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Template helper available as ${@fmt.xxx(...)}. */
@Component("fmt")
public class Formatters {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a", Locale.ENGLISH);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH);

    private final Clock clock;

    public Formatters(Clock clock) { this.clock = clock; }

    public String date(LocalDate d) { return d == null ? "—" : DATE.format(d); }
    public String dateTime(LocalDateTime d) { return d == null ? "—" : DATE_TIME.format(d); }
    public String time(LocalDateTime d) { return d == null ? "—" : TIME.format(d); }

    public String money(BigDecimal v) {
        if (v == null) return "—";
        return NumberFormat.getCurrencyInstance(Locale.of("en", "IN")).format(v);
    }

    public String hours(BigDecimal h) { return h == null ? "—" : h.setScale(2, RoundingMode.HALF_UP) + " h"; }

    public String ago(LocalDateTime t) {
        if (t == null) return "";
        long m = Duration.between(t, LocalDateTime.now(clock)).toMinutes();
        if (m < 1) return "just now";
        if (m < 60) return m + " min ago";
        if (m < 1440) return (m / 60) + " h ago";
        if (m < 10080) return (m / 1440) + " d ago";
        return date(t.toLocalDate());
    }
}
