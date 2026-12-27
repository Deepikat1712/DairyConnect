package com.dairyconnect.controller;

import com.dairyconnect.entity.User;
import com.dairyconnect.repository.CommissionTransactionRepository;
import com.dairyconnect.repository.PaymentRepository;
import com.dairyconnect.security.CustomUserDetails;
import com.dairyconnect.service.ComplaintService;
import com.dairyconnect.service.NotificationService;
import com.dairyconnect.service.SubscriptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Pages shared by several roles: notifications, complaints, subscription plans. */
@Controller
@RequiredArgsConstructor
public class SharedController {
    private final NotificationService notifications;
    private final ComplaintService complaints;
    private final SubscriptionService subscriptions;
    private final PaymentRepository paymentRepo;
    private final CommissionTransactionRepository commissionRepo;

    @GetMapping("/notifications")
    public String notifications(@AuthenticationPrincipal CustomUserDetails me, Model model) {
        model.addAttribute("items", notifications.latest(me.getUser()));
        model.addAttribute("active", "notifications");
        return "common/notifications";
    }

    @PostMapping("/notifications/read-all")
    public String readAll(@AuthenticationPrincipal CustomUserDetails me, RedirectAttributes ra) {
        notifications.markAllRead(me.getUser());
        ra.addFlashAttribute("success", "All notifications marked as read.");
        return "redirect:/notifications";
    }

    @GetMapping("/complaints")
    public String complaints(@AuthenticationPrincipal CustomUserDetails me, Model model) {
        model.addAttribute("items", complaints.forUser(me.getUser()));
        model.addAttribute("active", "complaints");
        return "common/complaints";
    }

    @PostMapping("/complaints")
    public String submit(@AuthenticationPrincipal CustomUserDetails me, @RequestParam String subject, @RequestParam String description, RedirectAttributes ra) {
        complaints.submit(me.getUser(), subject, description);
        ra.addFlashAttribute("success", "Complaint submitted. Admin will respond soon.");
        return "redirect:/complaints";
    }

    @GetMapping("/subscription")
    public String subscription(@AuthenticationPrincipal CustomUserDetails me, Model model) {
        User user = me.getUser();
        model.addAttribute("plans", subscriptions.activePlans());
        model.addAttribute("current", subscriptions.currentPlan(user));
        model.addAttribute("subscription", subscriptions.currentSubscription(user));
        model.addAttribute("history", subscriptions.history(user));
        model.addAttribute("charges", commissionRepo.findByUserOrderByCreatedAtDesc(user).stream().limit(20).toList());
        model.addAttribute("active", "subscription");
        return "common/subscription";
    }

    @PostMapping("/subscription/subscribe")
    public String subscribe(@AuthenticationPrincipal CustomUserDetails me, @RequestParam Long planId, RedirectAttributes ra) {
        ra.addFlashAttribute("success", subscriptions.subscribe(me.getUser(), planId));
        return "redirect:/subscription";
    }
}
