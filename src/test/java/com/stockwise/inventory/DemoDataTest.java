package com.stockwise.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import com.stockwise.inventory.dashboard.DashboardService;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/** Starts the application with sample data, as a demonstration would. */
@SpringBootTest(properties = {
        "app.demo-data=true",
        "app.demo-password=test-demo-password",
        "spring.datasource.url=jdbc:h2:mem:demo;MODE=PostgreSQL;DB_CLOSE_DELAY=-1"
})
@ActiveProfiles("test")
class DemoDataTest {

    @Autowired
    private DashboardService dashboard;

    @Test
    void sampleDataFillsEveryDashboardSection() {
        var stock = dashboard.stockSummary();
        var money = dashboard.moneySummary();

        assertThat(stock.productCount()).isEqualTo(16);
        assertThat(stock.expired()).isNotEmpty();
        assertThat(stock.expiringSoon()).isNotEmpty();
        assertThat(stock.lowStock()).isNotEmpty();
        assertThat(money.billsToday()).isEqualTo(3);
        assertThat(money.stockRetail()).isGreaterThan(money.stockCost());
        assertThat(money.expiredCost()).isGreaterThan(BigDecimal.ZERO);
    }
}
