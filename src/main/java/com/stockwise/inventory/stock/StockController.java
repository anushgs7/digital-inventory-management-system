package com.stockwise.inventory.stock;

import com.stockwise.inventory.common.BusinessException;
import com.stockwise.inventory.product.Product;
import com.stockwise.inventory.product.ProductService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.Arrays;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Stock list, receiving and adjustment pages. */
@Controller
@RequestMapping("/stock")
public class StockController {

    private final StockService stockService;
    private final ProductService productService;

    public StockController(StockService stockService, ProductService productService) {
        this.stockService = stockService;
        this.productService = productService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("batches", stockService.batchesInStock());
        return "stock/list";
    }

    /**
     * Step one is scanning a barcode. With a known barcode the page also shows the
     * quantity and expiry form; an unknown one leads to the new product form.
     */
    @GetMapping("/receive")
    public String receiveForm(@RequestParam(required = false) String barcode, Model model,
                              RedirectAttributes redirect) {
        if (barcode == null || barcode.isBlank()) {
            return "stock/receive";
        }
        var found = productService.findByBarcode(barcode);
        if (found.isEmpty()) {
            redirect.addAttribute("barcode", barcode.trim());
            redirect.addAttribute("next", "receive");
            return "redirect:/products/new";
        }
        Product product = found.get();
        ReceiveForm form = new ReceiveForm();
        form.setProductId(product.getId());
        form.setCostPrice(product.getCostPrice());
        model.addAttribute("product", product);
        model.addAttribute("receiveForm", form);
        return "stock/receive";
    }

    @PostMapping("/receive")
    public String receive(@Valid @ModelAttribute ReceiveForm receiveForm, BindingResult result,
                          Principal principal, Model model, RedirectAttributes redirect) {
        Product product = productService.get(receiveForm.getProductId());
        if (!result.hasErrors()) {
            try {
                stockService.receive(product.getId(), receiveForm.getQuantity(),
                        receiveForm.isNoExpiry() ? null : receiveForm.getExpiryDate(),
                        receiveForm.getCostPrice(), principal.getName());
                redirect.addFlashAttribute("success",
                        "Received " + receiveForm.getQuantity() + " x " + product.getName() + ".");
                // Back to the scanner, ready for the next item.
                return "redirect:/stock/receive";
            } catch (BusinessException e) {
                result.reject("stock", e.getMessage());
            }
        }
        model.addAttribute("product", product);
        return "stock/receive";
    }

    @GetMapping("/batches/{id}/adjust")
    public String adjustForm(@PathVariable Long id, Model model) {
        model.addAttribute("batch", stockService.batch(id));
        model.addAttribute("types", Arrays.stream(MovementType.values()).filter(MovementType::isAdjustment).toList());
        return "stock/adjust";
    }

    @PostMapping("/batches/{id}/adjust")
    public String adjust(@PathVariable Long id, @RequestParam int quantity, @RequestParam MovementType type,
                         @RequestParam String note, Principal principal, RedirectAttributes redirect) {
        if (note.length() > 200) {
            redirect.addFlashAttribute("error", "The note can be at most 200 characters.");
            return "redirect:/stock/batches/" + id + "/adjust";
        }
        try {
            stockService.adjust(id, quantity, type, note, principal.getName());
            redirect.addFlashAttribute("success", "Stock adjusted.");
            return "redirect:/stock";
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/stock/batches/" + id + "/adjust";
        }
    }
}
