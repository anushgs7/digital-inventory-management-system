package com.stockwise.inventory.common;

import com.stockwise.inventory.config.AppProperties;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Values that every page needs. */
@ControllerAdvice
public class GlobalModelAttributes {

    private final AppProperties properties;

    public GlobalModelAttributes(AppProperties properties) {
        this.properties = properties;
    }

    @ModelAttribute("shopName")
    public String shopName() {
        return properties.shopName();
    }

    @ModelAttribute("currency")
    public String currency() {
        return properties.currency();
    }
}
