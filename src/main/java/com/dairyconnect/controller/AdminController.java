package com.dairyconnect.controller;

import com.dairyconnect.entity.*;
import com.dairyconnect.repository.*;
import com.dairyconnect.security.CustomUserDetails;
import com.dairyconnect.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {
    private final UserRepository userRepo;
    private final BookingRepository bookingRepo;
    private final ComplaintRepository complaintRepo;
    private final CommissionTransactionRepository commissionRepo;
    private final AdminService adminService;
    private final BookingService bookingService;
    private final ComplaintService complaintService;
    private final PlatformSettingsService settings;
    private final SubscriptionPlanRepository planRepo;

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("farmers", userRepo.countByRole(Role.FARMER));
        model.addAttribute("consumers", userRepo.countByRole(Role.CONSUMER));
        model.addAttribute("partners", userRepo.countByRole(Role.DELIVERY_PARTNER));
        model.addAttribute("totalBookings", bookingRepo.count());
        model.addAttribute("completed", bookingRepo.countByCompletedAtIsNotNull());
        model.addAttribute("completedDeliveries", bookingRepo.countByFulfillmentAndCompletedAtIsNotNull(FulfillmentType.DELIVERY));
        model.addAttribute("cancelled", bookingRepo.countByStatus(BookingStatus.CANCELLED));
        model.addAttribute("outForDelivery", bookingRepo.countByStatus(BookingStatus.OUT_FOR_DELIVERY));
        model.addAttribute("openComplaints", complaintRepo.countByStatus(ComplaintStatus.OPEN));
        model.addAttribute("revenue", adminService.revenue());
        model.addAttribute("recent", bookingRepo.findAllByOrderByCreatedAtDesc().stream().limit(8).toList());
        model.addAttribute("active", "dashboard");
        return "admin/dashboard";
    }

    @GetMapping("/users")
    public String users(@RequestParam(required = false) Role role, Model model) {
        List<User> list = role == null ? userRepo.findAllByOrderByCreatedAtDesc() : userRepo.findByRoleOrderByCreatedAtDesc(role);
        model.addAttribute("users", list);
        model.addAttribute("filter", role);
        model.addAttribute("roles", Role.values());
        model.addAttribute("active", "users");
        return "admin/users";
    }

    @PostMapping("/users/{id}/toggle")
    public String toggle(@AuthenticationPrincipal CustomUserDetails me, @PathVariable Long id, RedirectAttributes ra) {
        boolean active = adminService.toggleUser(id, me.getUser().getId());
        ra.addFlashAttribute("success", active ? "Account activated." : "Account deactivated. The user is logged out immediately.");
        return "redirect:/admin/users";
    }

    @GetMapping("/orders")
    public String orders(Model model) {
        model.addAttribute("orders", bookingRepo.findAllByOrderByCreatedAtDesc());
        model.addAttribute("active", "orders");
        return "admin/orders";
    }

    @PostMapping("/orders/{id}/cancel")
    public String cancel(@PathVariable Long id, RedirectAttributes ra) {
        bookingService.cancelByAdmin(id);
        ra.addFlashAttribute("success", "Order #" + id + " cancelled and stock restored.");
        return "redirect:/admin/orders";
    }

    @GetMapping("/complaints")
    public String complaints(Model model) {
        model.addAttribute("complaints", complaintService.all());
        model.addAttribute("active", "complaints");
        return "admin/complaints";
    }

    @PostMapping("/complaints/{id}/resolve")
    public String resolve(@PathVariable Long id, @RequestParam String response, RedirectAttributes ra) {
        complaintService.resolve(id, response);
        ra.addFlashAttribute("success", "Complaint resolved.");
        return "redirect:/admin/complaints";
    }

    @GetMapping("/settings")
    public String settingsPage(Model model) {
        model.addAttribute("values", settings.all());
        model.addAttribute("labels", PlatformSettingsService.LABELS);
        model.addAttribute("active", "settings");
        return "admin/settings";
    }

    @PostMapping("/settings")
    public String saveSettings(@RequestParam Map<String, String> params, RedirectAttributes ra) {
        settings.update(params);
        ra.addFlashAttribute("success", "Pricing settings saved. New values apply to new registrations and orders.");
        return "redirect:/admin/settings";
    }

    @GetMapping("/plans")
    public String plans(Model model) {
        model.addAttribute("plans", planRepo.findAllByOrderByMonthlyPriceAsc());
        model.addAttribute("active", "plans");
        return "admin/plans";
    }

    @PostMapping("/plans")
    public String savePlan(@RequestParam(required = false) Long id, @RequestParam String name, @RequestParam BigDecimal monthlyPrice,
                           @RequestParam(required = false) String benefits, @RequestParam int reportLevel,
                           @RequestParam(defaultValue = "false") boolean replacesCommission,
                           @RequestParam(defaultValue = "false") boolean active, RedirectAttributes ra) {
        adminService.savePlan(id, name, monthlyPrice, benefits, reportLevel, replacesCommission, active);
        ra.addFlashAttribute("success", "Plan saved.");
        return "redirect:/admin/plans";
    }

    @GetMapping("/revenue")
    public String revenue(Model model) {
        model.addAttribute("revenue", adminService.revenue());
        model.addAttribute("transactions", commissionRepo.findAllByOrderByCreatedAtDesc().stream().limit(50).toList());
        model.addAttribute("active", "revenue");
        return "admin/revenue";
    }
}
