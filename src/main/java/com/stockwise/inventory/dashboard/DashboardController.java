package com.stockwise.inventory.dashboard;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** The home page. */
@Controller
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    /** Cashiers go straight to billing; others see the dashboard for their role. */
    @GetMapping("/")
    public String home(HttpServletRequest request, Model model) {
        if (request.isUserInRole("CASHIER")) {
            return "redirect:/billing";
        }
        model.addAttribute("stock", dashboardService.stockSummary());
        if (request.isUserInRole("OWNER")) {
            model.addAttribute("money", dashboardService.moneySummary());
        }
        return "dashboard";
    }
}
