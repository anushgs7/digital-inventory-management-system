package com.stockwise.inventory.sales;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.security.Principal;
import java.util.List;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** The checkout endpoint called by the billing page. */
@RestController
public class SalesApiController {

    private final BillingService billingService;

    public SalesApiController(BillingService billingService) {
        this.billingService = billingService;
    }

    public record CheckoutRequest(@NotEmpty @Size(max = 100) List<@Valid CartLine> items) {
    }

    public record CheckoutResponse(Long saleId) {
    }

    @PostMapping("/api/sales")
    public CheckoutResponse checkout(@Valid @RequestBody CheckoutRequest request, Principal principal) {
        return new CheckoutResponse(billingService.checkout(request.items(), principal.getName()));
    }
}
