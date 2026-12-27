package com.dairyconnect.controller;

import com.dairyconnect.dto.ProfileForm;
import com.dairyconnect.entity.*;
import com.dairyconnect.exception.BusinessException;
import com.dairyconnect.repository.BookingRepository;
import com.dairyconnect.security.CustomUserDetails;
import com.dairyconnect.service.*;
import com.dairyconnect.util.Money;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
import java.util.List;

@Controller
@RequestMapping("/delivery")
@RequiredArgsConstructor
public class DeliveryController {
    private final ProfileService profiles;
    private final BookingService bookingService;
    private final BookingRepository bookingRepo;
    private final ReportService reports;
    private final ReviewService reviews;
    private final SubscriptionService subscriptions;
    private final ChargeService charges;
    private final PlatformSettingsService settings;

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal CustomUserDetails me, Model model) {
        User user = me.getUser();
        List<Booking> mine = bookingRepo.findByDeliveryPartnerOrderByCreatedAtDesc(user);
        model.addAttribute("profile", profiles.partner(user));
        model.addAttribute("openRequests", bookingService.availableRequests(user).size());
        model.addAttribute("inProgress", mine.stream().filter(b -> !b.isClosed()).count());
        model.addAttribute("completed", mine.stream().filter(Booking::isCompleted).count());
        model.addAttribute("report", reports.partnerReport(user));
        model.addAttribute("plan", subscriptions.currentPlan(user));
        model.addAttribute("rating", reviews.average(user));
        model.addAttribute("ratingCount", reviews.count(user));
        model.addAttribute("active", "dashboard");
        return "delivery/dashboard";
    }

    @PostMapping("/availability")
    public String toggle(@AuthenticationPrincipal CustomUserDetails me, RedirectAttributes ra) {
        boolean now = profiles.toggleAvailability(me.getUser());
        ra.addFlashAttribute("success", now ? "You are now Available for new requests." : "You are now Unavailable. You will not get new request alerts.");
        return "redirect:/delivery/dashboard";
    }

    @GetMapping("/profile")
    public String profile(@AuthenticationPrincipal CustomUserDetails me, Model model) {
        User user = me.getUser();
        DeliveryPartnerProfile p = profiles.partner(user);
        ProfileForm f = new ProfileForm();
        f.setFullName(user.getFullName()); f.setPhone(user.getPhone());
        f.setServiceArea(p.getServiceArea()); f.setCity(p.getCity()); f.setPincode(p.getPincode()); f.setVehicleType(p.getVehicleType());
        model.addAttribute("form", f);
        model.addAttribute("role", "DELIVERY_PARTNER");
        model.addAttribute("action", "/delivery/profile");
        model.addAttribute("active", "profile");
        return "common/profile";
    }

    @PostMapping("/profile")
    public String saveProfile(@AuthenticationPrincipal CustomUserDetails me, @Valid @ModelAttribute("form") ProfileForm form,
                              BindingResult br, RedirectAttributes ra) {
        if (br.hasErrors()) throw new BusinessException(br.getAllErrors().get(0).getDefaultMessage());
        profiles.updatePartner(me.getUser(), form);
        ra.addFlashAttribute("success", "Profile saved.");
        return "redirect:/delivery/profile";
    }

    @GetMapping("/available")
    public String available(@AuthenticationPrincipal CustomUserDetails me, Model model) {
        User user = me.getUser();
        BigDecimal charge = settings.deliveryCharge();
        BigDecimal commission = charges.deliveryCommission(user, charge);
        model.addAttribute("requests", bookingService.availableRequests(user));
        model.addAttribute("profile", profiles.partner(user));
        model.addAttribute("deliveryCharge", charge);
        model.addAttribute("commission", commission);
        model.addAttribute("youEarn", charge.subtract(commission));
        model.addAttribute("active", "available");
        return "delivery/available";
    }

    @PostMapping("/orders/{id}/accept")
    public String accept(@AuthenticationPrincipal CustomUserDetails me, @PathVariable Long id, RedirectAttributes ra) {
        bookingService.acceptDelivery(me.getUser(), id);
        ra.addFlashAttribute("success", "Order #" + id + " accepted. Now choose a farmer who has the milk.");
        return "redirect:/delivery/orders/" + id + "/farmers";
    }

    @PostMapping("/orders/{id}/decline")
    public String decline(@AuthenticationPrincipal CustomUserDetails me, @PathVariable Long id, RedirectAttributes ra) {
        bookingService.declineDelivery(me.getUser(), id);
        ra.addFlashAttribute("success", "Request hidden from your list.");
        return "redirect:/delivery/available";
    }

    @GetMapping("/orders")
    public String orders(@AuthenticationPrincipal CustomUserDetails me, @RequestParam(defaultValue = "active") String view, Model model) {
        boolean completed = "completed".equals(view);
        List<Booking> list = bookingRepo.findByDeliveryPartnerOrderByCreatedAtDesc(me.getUser()).stream()
                .filter(b -> completed == b.isClosed()).toList();
        model.addAttribute("orders", list);
        model.addAttribute("completedView", completed);
        model.addAttribute("active", completed ? "completed" : "orders");
        return "delivery/orders";
    }

    @GetMapping("/orders/{id}/farmers")
    public String farmers(@AuthenticationPrincipal CustomUserDetails me, @PathVariable Long id,
                          @RequestParam(required = false) String location, Model model) {
        Booking b = bookingService.partnerBooking(me.getUser(), id);
        model.addAttribute("b", b);
        model.addAttribute("farmers", bookingService.candidateFarmers(me.getUser(), id, location));
        model.addAttribute("location", location);
        model.addAttribute("active", "orders");
        return "delivery/farmers";
    }

    @PostMapping("/orders/{id}/request")
    public String request(@AuthenticationPrincipal CustomUserDetails me, @PathVariable Long id, @RequestParam Long productId, RedirectAttributes ra) {
        bookingService.sendCollectionRequest(me.getUser(), id, productId);
        ra.addFlashAttribute("success", "Collection request sent. You will be notified when the farmer answers.");
        return "redirect:/delivery/orders";
    }

    @PostMapping("/orders/{id}/collected")
    public String collected(@AuthenticationPrincipal CustomUserDetails me, @PathVariable Long id, RedirectAttributes ra) {
        bookingService.partnerMarkCollected(me.getUser(), id);
        ra.addFlashAttribute("success", "Milk marked as collected.");
        return "redirect:/delivery/orders";
    }

    @PostMapping("/orders/{id}/out")
    public String out(@AuthenticationPrincipal CustomUserDetails me, @PathVariable Long id, RedirectAttributes ra) {
        bookingService.partnerOutForDelivery(me.getUser(), id);
        ra.addFlashAttribute("success", "Order marked out for delivery.");
        return "redirect:/delivery/orders";
    }

    @PostMapping("/orders/{id}/delivered")
    public String delivered(@AuthenticationPrincipal CustomUserDetails me, @PathVariable Long id, RedirectAttributes ra) {
        bookingService.partnerDelivered(me.getUser(), id);
        ra.addFlashAttribute("success", "Delivery completed. Your earnings were updated.");
        return "redirect:/delivery/orders?view=completed";
    }

    @GetMapping("/earnings")
    public String earnings(@AuthenticationPrincipal CustomUserDetails me, Model model) {
        User user = me.getUser();
        model.addAttribute("report", reports.partnerReport(user));
        model.addAttribute("plan", subscriptions.currentPlan(user));
        model.addAttribute("waived", subscriptions.waivesCommission(user));
        model.addAttribute("commissionPercent", settings.commissionPercent());
        model.addAttribute("reviews", reviews.received(user));
        model.addAttribute("active", "earnings");
        return "delivery/earnings";
    }
}
