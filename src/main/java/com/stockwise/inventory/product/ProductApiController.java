package com.stockwise.inventory.product;

import com.stockwise.inventory.common.BusinessException;
import com.stockwise.inventory.common.NotFoundException;
import com.stockwise.inventory.stock.StockService;
import java.math.BigDecimal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Barcode lookup used by the billing page. */
@RestController
public class ProductApiController {

    private final ProductService productService;
    private final StockService stockService;

    public ProductApiController(ProductService productService, StockService stockService) {
        this.productService = productService;
        this.stockService = stockService;
    }

    /**
     * What the billing page needs to know about a scanned product. The cost price is
     * left out on purpose, because cashiers must not see it.
     */
    public record ProductLookup(Long id, String name, String barcode, BigDecimal sellingPrice, long available) {
    }

    @GetMapping("/api/products/lookup")
    public ProductLookup lookup(@RequestParam String code) {
        Product product = productService.findByBarcode(code)
                .orElseThrow(() -> new NotFoundException("No product has the barcode " + code.trim()));
        if (!product.isActive()) {
            throw new BusinessException(product.getName() + " is no longer sold.");
        }
        return new ProductLookup(product.getId(), product.getName(), product.getBarcode(),
                product.getSellingPrice(), stockService.sellableQuantity(product.getId()));
    }
}
