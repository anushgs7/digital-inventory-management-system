package com.stockwise.inventory.common;

import com.stockwise.inventory.config.AppProperties;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import org.springframework.stereotype.Component;

/** Formatting helpers for templates, used as {@code ${@fmt.money(value)}}. */
@Component("fmt")
public class Formatter {

    private final String currency;

    public Formatter(AppProperties properties) {
        this.currency = properties.currency();
    }

    /** Formats an amount with the currency symbol, for example {@code ₹1,234.50}. */
    public String money(BigDecimal amount) {
        // DecimalFormat is not thread-safe, so a new one is made for each call.
        DecimalFormat format = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.US));
        return currency + format.format(amount == null ? BigDecimal.ZERO : amount);
    }
}
