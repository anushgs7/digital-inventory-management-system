package com.stockwise.inventory.user;

import com.stockwise.inventory.common.BusinessException;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** The login page and the owner's user management page. */
@Controller
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    /** The form posts back to {@code /login}, which Spring Security handles. */
    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/users")
    public String list(Model model) {
        model.addAttribute("userForm", new UserForm());
        return showList(model);
    }

    @PostMapping("/users")
    public String create(@Valid @ModelAttribute("userForm") UserForm form, BindingResult result,
                         Model model, RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                AppUser user = userService.create(form.getUsername(), form.getPassword(), form.getRole());
                redirect.addFlashAttribute("success", "Created user " + user.getUsername() + ".");
                return "redirect:/users";
            } catch (BusinessException e) {
                result.rejectValue("username", "taken", e.getMessage());
            }
        }
        return showList(model);
    }

    @PostMapping("/users/{id}/enabled")
    public String setEnabled(@PathVariable Long id, @RequestParam boolean enabled,
                             Principal principal, RedirectAttributes redirect) {
        try {
            userService.setEnabled(id, enabled, principal.getName());
            redirect.addFlashAttribute("success", enabled ? "User enabled." : "User disabled.");
        } catch (BusinessException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/users";
    }

    private String showList(Model model) {
        model.addAttribute("users", userService.findAll());
        model.addAttribute("roles", Role.values());
        return "users";
    }
}
