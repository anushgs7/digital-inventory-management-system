package com.stockwise.inventory.product;

import com.stockwise.inventory.common.BusinessException;
import com.stockwise.inventory.stock.StockService;
import jakarta.validation.Valid;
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

/** Product list, add, edit and deactivate pages. */
@Controller
@RequestMapping("/products")
public class ProductController {

    private final ProductService productService;
    private final StockService stockService;

    public ProductController(ProductService productService, StockService stockService) {
        this.productService = productService;
        this.stockService = stockService;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String q, Model model) {
        model.addAttribute("q", q);
        model.addAttribute("products", productService.search(q));
        model.addAttribute("quantities", stockService.sellableQuantities());
        return "products/list";
    }

    /**
     * The empty product form.
     *
     * @param barcode pre-filled when an unknown code was scanned
     * @param next    {@code receive} to continue to receiving stock after saving
     */
    @GetMapping("/new")
    public String newForm(@RequestParam(required = false) String barcode,
                          @RequestParam(required = false) String next, Model model) {
        ProductForm form = new ProductForm();
        form.setBarcode(barcode);
        model.addAttribute("productForm", form);
        model.addAttribute("next", next);
        return "products/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute ProductForm productForm, BindingResult result,
                         @RequestParam(required = false) String next, Model model,
                         RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                Product product = productService.create(productForm);
                redirect.addFlashAttribute("success", "Added " + product.getName() + ".");
                if ("receive".equals(next)) {
                    redirect.addAttribute("barcode", product.getBarcode());
                    return "redirect:/stock/receive";
                }
                return "redirect:/products";
            } catch (BusinessException e) {
                result.rejectValue("barcode", "duplicate", e.getMessage());
            }
        }
        model.addAttribute("next", next);
        return "products/form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Product product = productService.get(id);
        model.addAttribute("product", product);
        model.addAttribute("productForm", ProductForm.from(product));
        return "products/form";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute ProductForm productForm,
                         BindingResult result, Model model, RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                productService.update(id, productForm);
                redirect.addFlashAttribute("success", "Product saved.");
                return "redirect:/products";
            } catch (BusinessException e) {
                result.rejectValue("barcode", "duplicate", e.getMessage());
            }
        }
        model.addAttribute("product", productService.get(id));
        return "products/form";
    }

    @PostMapping("/{id}/active")
    public String setActive(@PathVariable Long id, @RequestParam boolean active, RedirectAttributes redirect) {
        productService.setActive(id, active);
        redirect.addFlashAttribute("success", active ? "Product activated." : "Product deactivated.");
        return "redirect:/products";
    }
}
