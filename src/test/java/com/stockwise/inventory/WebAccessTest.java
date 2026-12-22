package com.stockwise.inventory;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.stockwise.inventory.product.Product;
import com.stockwise.inventory.sales.BillingService;
import com.stockwise.inventory.sales.CartLine;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** Who may open what, and that every page renders. */
@AutoConfigureMockMvc
class WebAccessTest extends IntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private BillingService billingService;

    private final RequestPostProcessor owner = user("owner").roles("OWNER");
    private final RequestPostProcessor manager = user("manager").roles("INVENTORY_MANAGER");
    private final RequestPostProcessor cashier = user("cashier").roles("CASHIER");

    @Test
    void everyPageRendersForTheOwner() throws Exception {
        Product product = newProduct("10.00");
        var batch = stockService.receive(product.getId(), 8, today().plusDays(3), BigDecimal.ONE, "owner");
        stockService.addOpeningStock(product.getId(), 2, today().minusDays(3), BigDecimal.ONE, "owner");
        Long saleId = billingService.checkout(List.of(new CartLine(product.getId(), 1)), "owner");

        for (String url : List.of("/", "/users", "/products", "/products/new",
                "/products/" + product.getId() + "/edit", "/stock", "/stock/receive",
                "/stock/receive?barcode=" + product.getBarcode(), "/stock/batches/" + batch.getId() + "/adjust",
                "/billing", "/sales", "/sales/" + saleId)) {
            mvc.perform(get(url).with(owner)).andExpect(status().isOk());
        }
        mvc.perform(get("/login")).andExpect(status().isOk());
    }

    @Test
    void cashiersCanBillButCannotTouchStockOrUsers() throws Exception {
        mvc.perform(get("/billing").with(cashier)).andExpect(status().isOk());
        mvc.perform(get("/").with(cashier)).andExpect(redirectedUrl("/billing"));
        for (String url : List.of("/products", "/stock", "/stock/receive", "/users")) {
            mvc.perform(get(url).with(cashier)).andExpect(status().isForbidden());
        }
    }

    @Test
    void managersHandleStockButCannotBillOrSeeMoneyTotals() throws Exception {
        mvc.perform(get("/stock").with(manager)).andExpect(status().isOk());
        mvc.perform(get("/billing").with(manager)).andExpect(status().isForbidden());
        mvc.perform(get("/sales").with(manager)).andExpect(status().isForbidden());
        mvc.perform(get("/users").with(manager)).andExpect(status().isForbidden());
        mvc.perform(get("/").with(manager))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Stock value"))))
                .andExpect(content().string(not(containsString("Sales today"))));
    }

    @Test
    void visitorsAreSentToLoginAndScriptsGet401() throws Exception {
        mvc.perform(get("/products")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/api/products/lookup").param("code", "x")).andExpect(status().isUnauthorized());
    }

    @Test
    void unknownBarcodeOnReceiveOpensTheNewProductForm() throws Exception {
        mvc.perform(get("/stock/receive").param("barcode", "NEW-CODE").with(manager))
                .andExpect(redirectedUrl("/products/new?barcode=NEW-CODE&next=receive"));
    }

    @Test
    void barcodeLookupDoesNotRevealCostPrice() throws Exception {
        Product product = newProduct("10.00");

        mvc.perform(get("/api/products/lookup").param("code", product.getBarcode()).with(cashier))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(product.getName()))
                .andExpect(jsonPath("$.costPrice").doesNotExist());
    }

    @Test
    void checkoutNeedsACsrfTokenAndReportsShortStock() throws Exception {
        Product product = newProduct("10.00");
        String cart = "{\"items\":[{\"productId\":" + product.getId() + ",\"quantity\":1}]}";

        mvc.perform(post("/api/sales").contentType(MediaType.APPLICATION_JSON).content(cart).with(cashier))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/sales").contentType(MediaType.APPLICATION_JSON).content(cart)
                        .with(cashier).with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Not enough stock")));
    }

    @Test
    void receivingRequiresAnExpiryDateOrTheNoExpiryBox() throws Exception {
        Product product = newProduct("10.00");

        mvc.perform(post("/stock/receive").with(manager).with(csrf())
                        .param("productId", product.getId().toString())
                        .param("quantity", "5")
                        .param("costPrice", "2.00"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Enter the expiry date")));
        org.assertj.core.api.Assertions.assertThat(stockService.sellableQuantity(product.getId())).isZero();
    }
}
