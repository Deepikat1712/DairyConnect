package com.dairyconnect.util;

import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Template helper, used as ${@fmt.money(x)} */
@Component("fmt")
public class Fmt {
    private static final DateTimeFormatter D = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a", Locale.ENGLISH);

    public String money(BigDecimal v) {
        if (v == null) return "—";
        return "₹" + new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.US)).format(v);
    }
    public String qty(BigDecimal v) { return v == null ? "—" : v.stripTrailingZeros().toPlainString() + " L"; }
    public String date(LocalDate d) { return d == null ? "—" : d.format(D); }
    public String dateTime(LocalDateTime d) { return d == null ? "—" : d.format(DT); }
    public String rating(double r, long count) { return count == 0 ? "No ratings yet" : String.format(Locale.US, "%.1f / 5 (%d)", r, count); }
}
