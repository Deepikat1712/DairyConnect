package com.dairyconnect.controller;

import com.dairyconnect.dto.RegistrationForm;
import com.dairyconnect.entity.Role;
import com.dairyconnect.repository.UserRepository;
import com.dairyconnect.security.CustomUserDetails;
import com.dairyconnect.security.RoleRedirect;
import com.dairyconnect.service.PlatformSettingsService;
import com.dairyconnect.service.RegistrationService;
import com.dairyconnect.service.SearchService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.time.LocalDate;

@Controller
@RequiredArgsConstructor
public class HomeController {
    private final SearchService searchService;
    private final PlatformSettingsService settings;
    private final RegistrationService registrationService;
    private final UserRepository userRepo;

    @InitBinder("form")
    void initBinder(WebDataBinder binder) { binder.setDisallowedFields("role"); }

    @GetMapping("/")
    public String index(Model model) {
        var board = searchService.search(null, null, null, true, LocalDate.now(), null, null);
        model.addAttribute("board", board.size() > 5 ? board.subList(0, 5) : board);
        model.addAttribute("feeFarmer", settings.registrationFee(Role.FARMER));
        model.addAttribute("feeConsumer", settings.registrationFee(Role.CONSUMER));
        model.addAttribute("feePartner", settings.registrationFee(Role.DELIVERY_PARTNER));
        return "index";
    }

    @GetMapping("/login")
    public String login() {
        if (currentRole() != null) return "redirect:/dashboard";
        return "auth/login";
    }

    @GetMapping("/dashboard")
    public String dashboard() {
        Role role = currentRole();
        return role == null ? "redirect:/login" : "redirect:" + RoleRedirect.dashboardFor(role);
    }

    @GetMapping("/access-denied")
    public String denied() { return "access-denied"; }

    @GetMapping("/register/{type}")
    public String registerForm(@PathVariable String type, Model model) {
        Role role = roleOf(type);
        RegistrationForm form = new RegistrationForm();
        form.setRole(role);
        model.addAttribute("form", form);
        prepare(model, role);
        return "auth/register";
    }

    @PostMapping("/register/{type}")
    public String register(@PathVariable String type, @Valid @ModelAttribute("form") RegistrationForm form,
                           BindingResult br, Model model, RedirectAttributes ra) {
        Role role = roleOf(type);
        form.setRole(role);
        switch (role) {
            case FARMER -> { need(br, "village", form.getVillage(), "Village is required"); need(br, "city", form.getCity(), "City is required"); }
            case CONSUMER -> { need(br, "addressLine", form.getAddressLine(), "Address is required"); need(br, "city", form.getCity(), "City is required"); }
            default -> { need(br, "serviceArea", form.getServiceArea(), "Service area is required"); need(br, "city", form.getCity(), "City is required"); }
        }
        if (form.getPincode() == null || !form.getPincode().matches("^[1-9]\\d{5}$")) br.rejectValue("pincode", "pincode.invalid", "Enter a valid 6-digit pincode");
        if (form.getPassword() != null && !form.getPassword().equals(form.getConfirmPassword())) br.rejectValue("confirmPassword", "password.mismatch", "Passwords do not match");
        if (form.getEmail() != null && userRepo.existsByEmailIgnoreCase(form.getEmail().trim())) br.rejectValue("email", "email.exists", "An account with this email already exists");
        if (br.hasErrors()) {
            prepare(model, role);
            return "auth/register";
        }
        registrationService.register(form);
        ra.addFlashAttribute("success", "Registration complete. Please log in.");
        return "redirect:/login";
    }

    private void prepare(Model model, Role role) {
        model.addAttribute("role", role);
        model.addAttribute("fee", settings.registrationFee(role));
        model.addAttribute("postUrl", "/register/" + (role == Role.FARMER ? "farmer" : role == Role.CONSUMER ? "consumer" : "delivery"));
    }

    private void need(BindingResult br, String field, String value, String message) {
        if (value == null || value.isBlank()) br.rejectValue(field, field + ".required", message);
    }

    private Role roleOf(String type) {
        return switch (type) {
            case "farmer" -> Role.FARMER;
            case "consumer" -> Role.CONSUMER;
            case "delivery" -> Role.DELIVERY_PARTNER;
            default -> throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        };
    }

    private Role currentRole() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getPrincipal() instanceof CustomUserDetails d ? d.getUser().getRole() : null;
    }
}
