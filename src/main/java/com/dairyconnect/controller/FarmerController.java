package com.dairyconnect.controller;

import com.dairyconnect.dto.ProfileForm;
import com.dairyconnect.entity.*;
import com.dairyconnect.exception.BusinessException;
import com.dairyconnect.repository.*;
import com.dairyconnect.security.CustomUserDetails;
import com.dairyconnect.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/farmer")
@RequiredArgsConstructor
public class FarmerController {
    private final ProfileService profiles;
    private final BookingService bookingService;
    private final BookingRepository bookingRepo;
    private final DeliveryAssignmentRepository assignmentRepo;
    private final StockService stockService;
    private final ReportService reports;
    private final ReviewService reviews;
    private final SubscriptionService subscriptions;
    private final PlatformSettingsService settings;

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal CustomUserDetails me, Model model) {
        User user = me.getUser();
        FarmerProfile farmer = profiles.farmer(user);
        List<Booking> bookings = bookingRepo.findByFarmerOrderByCreatedAtDesc(farmer);
        BigDecimal todayLeft = BigDecimal.ZERO;
        for (DailyAvailability a : profiles.upcoming(farmer)) {
            if (a.getAvailableDate().equals(LocalDate.now())) todayLeft = todayLeft.add(a.getRemaining());
        }
        model.addAttribute("active", "dashboard");
        model.addAttribute("farmer", farmer);
        model.addAttribute("todayLeft", todayLeft);
        model.addAttribute("pendingBookings", bookings.stream().filter(b -> b.getStatus() == BookingStatus.PENDING).count());
        model.addAttribute("pendingRequests", assignmentRepo.countByFarmerAndStatus(farmer, AssignmentStatus.REQUESTED));
        model.addAttribute("completed", bookings.stream().filter(Booking::isCompleted).count());
        model.addAttribute("report", reports.farmerReport(farmer));
        model.addAttribute("plan", subscriptions.currentPlan(user));
        model.addAttribute("recent", bookings.stream().limit(5).toList());
        return "farmer/dashboard";
    }

    @GetMapping("/profile")
    public String profile(@AuthenticationPrincipal CustomUserDetails me, Model model) {
        User user = me.getUser();
        FarmerProfile p = profiles.farmer(user);
        ProfileForm f = new ProfileForm();
        f.setFullName(user.getFullName()); f.setPhone(user.getPhone());
        f.setFarmName(p.getFarmName()); f.setVillage(p.getVillage()); f.setArea(p.getArea()); f.setCity(p.getCity());
        f.setDistrict(p.getDistrict()); f.setPincode(p.getPincode()); f.setAddressLine(p.getAddressLine());
        f.setLatitude(p.getLatitude()); f.setLongitude(p.getLongitude()); f.setDescription(p.getDescription());
        model.addAttribute("form", f);
        model.addAttribute("role", "FARMER");
        model.addAttribute("action", "/farmer/profile");
        model.addAttribute("active", "profile");
        model.addAttribute("map", true);
        return "common/profile";
    }

    @PostMapping("/profile")
    public String saveProfile(@AuthenticationPrincipal CustomUserDetails me, @Valid @ModelAttribute("form") ProfileForm form,
                              BindingResult br, RedirectAttributes ra) {
        if (br.hasErrors()) throw new BusinessException(br.getAllErrors().get(0).getDefaultMessage());
        profiles.updateFarmer(me.getUser(), form);
        ra.addFlashAttribute("success", "Profile saved.");
        return "redirect:/farmer/profile";
    }

    @GetMapping("/availability")
    public String availability(@AuthenticationPrincipal CustomUserDetails me, Model model) {
        FarmerProfile farmer = profiles.farmer(me.getUser());
        model.addAttribute("products", profiles.products(farmer));
        model.addAttribute("rows", profiles.upcoming(farmer));
        model.addAttribute("milkTypes", MilkType.values());
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("maxDate", LocalDate.now().plusDays(14));
        model.addAttribute("active", "availability");
        return "farmer/availability";
    }

    @PostMapping("/products")
    public String saveProduct(@AuthenticationPrincipal CustomUserDetails me, @RequestParam MilkType milkType,
                              @RequestParam BigDecimal pricePerLitre, @RequestParam(defaultValue = "false") boolean active,
                              RedirectAttributes ra) {
        profiles.saveProduct(me.getUser(), milkType, pricePerLitre, active);
        ra.addFlashAttribute("success", milkType.getLabel() + " price saved.");
        return "redirect:/farmer/availability";
    }

    @PostMapping("/availability")
    public String saveAvailability(@AuthenticationPrincipal CustomUserDetails me, @RequestParam MilkType milkType,
                                   @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                   @RequestParam BigDecimal morning, @RequestParam BigDecimal evening, RedirectAttributes ra) {
        profiles.setAvailability(me.getUser(), milkType, date, morning, evening);
        ra.addFlashAttribute("success", "Availability updated for " + date + ".");
        return "redirect:/farmer/availability";
    }

    @GetMapping("/bookings")
    public String bookings(@AuthenticationPrincipal CustomUserDetails me, @RequestParam(defaultValue = "active") String view, Model model) {
        FarmerProfile farmer = profiles.farmer(me.getUser());
        boolean history = "history".equals(view);
        List<Booking> list = bookingRepo.findByFarmerOrderByCreatedAtDesc(farmer).stream()
                .filter(b -> history == b.isClosed()).toList();
        model.addAttribute("bookings", list);
        model.addAttribute("history", history);
        model.addAttribute("chargePercent", settings.performancePercent());
        model.addAttribute("active", history ? "history" : "bookings");
        return "farmer/bookings";
    }

    @PostMapping("/bookings/{id}/accept")
    public String accept(@AuthenticationPrincipal CustomUserDetails me, @PathVariable Long id, RedirectAttributes ra) {
        bookingService.farmerDecide(me.getUser(), id, true);
        ra.addFlashAttribute("success", "Booking #" + id + " confirmed. Milk is reserved for the customer.");
        return "redirect:/farmer/bookings";
    }

    @PostMapping("/bookings/{id}/reject")
    public String reject(@AuthenticationPrincipal CustomUserDetails me, @PathVariable Long id, RedirectAttributes ra) {
        bookingService.farmerDecide(me.getUser(), id, false);
        ra.addFlashAttribute("success", "Booking #" + id + " rejected and the milk was returned to your stock.");
        return "redirect:/farmer/bookings";
    }

    @PostMapping("/bookings/{id}/collected")
    public String collected(@AuthenticationPrincipal CustomUserDetails me, @PathVariable Long id, RedirectAttributes ra) {
        bookingService.farmerMarkCollected(me.getUser(), id);
        ra.addFlashAttribute("success", "Booking #" + id + " marked as collected.");
        return "redirect:/farmer/bookings";
    }

    @GetMapping("/requests")
    public String requests(@AuthenticationPrincipal CustomUserDetails me, Model model) {
        FarmerProfile farmer = profiles.farmer(me.getUser());
        model.addAttribute("requests", assignmentRepo.findByFarmerOrderByRequestedAtDesc(farmer));
        model.addAttribute("active", "requests");
        return "farmer/requests";
    }

    @PostMapping("/requests/{id}/accept")
    public String acceptRequest(@AuthenticationPrincipal CustomUserDetails me, @PathVariable Long id, RedirectAttributes ra) {
        bookingService.farmerRespondToCollection(me.getUser(), id, true);
        ra.addFlashAttribute("success", "Collection request confirmed. The delivery partner will visit you.");
        return "redirect:/farmer/requests";
    }

    @PostMapping("/requests/{id}/reject")
    public String rejectRequest(@AuthenticationPrincipal CustomUserDetails me, @PathVariable Long id, RedirectAttributes ra) {
        bookingService.farmerRespondToCollection(me.getUser(), id, false);
        ra.addFlashAttribute("success", "Collection request rejected.");
        return "redirect:/farmer/requests";
    }

    @GetMapping("/earnings")
    public String earnings(@AuthenticationPrincipal CustomUserDetails me, Model model) {
        User user = me.getUser();
        FarmerProfile farmer = profiles.farmer(user);
        model.addAttribute("report", reports.farmerReport(farmer));
        model.addAttribute("plan", subscriptions.currentPlan(user));
        model.addAttribute("waived", subscriptions.waivesCommission(user));
        model.addAttribute("chargePercent", settings.performancePercent());
        model.addAttribute("reviews", reviews.received(user));
        model.addAttribute("active", "earnings");
        return "farmer/earnings";
    }
}
