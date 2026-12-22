package com.stockwise.inventory.sales;

import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** The billing page, bill history and receipts. */
@Controller
public class SalesController {

    private final BillingService billingService;

    public SalesController(BillingService billingService) {
        this.billingService = billingService;
    }

    /** The cart itself lives in the browser; see {@code static/js/billing.js}. */
    @GetMapping("/billing")
    public String billing() {
        return "sales/billing";
    }

    @GetMapping("/sales")
    public String history(Principal principal, HttpServletRequest request, Model model) {
        model.addAttribute("sales", billingService.recent(principal.getName(), request.isUserInRole("OWNER")));
        return "sales/history";
    }

    @GetMapping("/sales/{id}")
    public String receipt(@PathVariable Long id, Principal principal, HttpServletRequest request, Model model) {
        model.addAttribute("receipt",
                billingService.receipt(id, principal.getName(), request.isUserInRole("OWNER")));
        return "sales/receipt";
    }
}
