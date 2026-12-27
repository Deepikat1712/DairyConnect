package com.dairyconnect.controller;

import com.dairyconnect.dto.FarmerCard;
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
import java.util.stream.Collectors;

@Controller
@RequestMapping("/consumer")
@RequiredArgsConstructor
public class ConsumerController {
    private final ProfileService profiles;
    private final SearchService searchService;
    private final BookingService bookingService;
    private final BookingRepository bookingRepo;
    private final PaymentRepository paymentRepo;
    private final MilkProductRepository productRepo;
    private final DailyAvailabilityRepository availabilityRepo;
    private final ReviewService reviews;
    private final PlatformSettingsService settings;

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal CustomUserDetails me, Model model) {
        User user = me.getUser();
        ConsumerProfile profile = profiles.consumer(user);
        List<Booking> orders = bookingRepo.findByConsumerOrderByCreatedAtDesc(user);
        BigDecimal spent = orders.stream().filter(Booking::isCompleted).map(Booking::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        model.addAttribute("profile", profile);
        model.addAttribute("activeOrders", orders.stream().filter(o -> !o.isClosed()).count());
        model.addAttribute("completedOrders", orders.stream().filter(Booking::isCompleted).count());
        model.addAttribute("spent", spent);
        model.addAttribute("recent", orders.stream().limit(5).toList());
        model.addAttribute("nearby", searchService.search(profile.getPincode(), null, null, true, LocalDate.now(), null, null).stream().limit(3).toList());
        model.addAttribute("active", "dashboard");
        return "consumer/dashboard";
    }

    @GetMapping("/profile")
    public String profile(@AuthenticationPrincipal CustomUserDetails me, Model model) {
        User user = me.getUser();
        ConsumerProfile p = profiles.consumer(user);
        ProfileForm f = new ProfileForm();
        f.setFullName(user.getFullName()); f.setPhone(user.getPhone());
        f.setAddressLine(p.getAddressLine()); f.setArea(p.getArea()); f.setCity(p.getCity());
        f.setDistrict(p.getDistrict()); f.setPincode(p.getPincode());
        model.addAttribute("form", f);
        model.addAttribute("role", "CONSUMER");
        model.addAttribute("action", "/consumer/profile");
        model.addAttribute("active", "profile");
        return "common/profile";
    }

    @PostMapping("/profile")
    public String saveProfile(@AuthenticationPrincipal CustomUserDetails me, @Valid @ModelAttribute("form") ProfileForm form,
                              BindingResult br, RedirectAttributes ra) {
        if (br.hasErrors()) throw new BusinessException(br.getAllErrors().get(0).getDefaultMessage());
        profiles.updateConsumer(me.getUser(), form);
        ra.addFlashAttribute("success", "Profile saved.");
        return "redirect:/consumer/profile";
    }

    @GetMapping("/search")
    public String search(@RequestParam(required = false) String location, @RequestParam(required = false) MilkType milkType,
                         @RequestParam(required = false) BigDecimal maxPrice,
                         @RequestParam(defaultValue = "false") boolean onlyAvailable,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                         @RequestParam(required = false) TimeSlot slot, Model model) {
        LocalDate d = date == null ? LocalDate.now() : date;
        List<FarmerCard> results = searchService.search(location, milkType, maxPrice, onlyAvailable, d, slot, null);
        model.addAttribute("results", results);
        model.addAttribute("location", location);
        model.addAttribute("milkType", milkType);
        model.addAttribute("maxPrice", maxPrice);
        model.addAttribute("onlyAvailable", onlyAvailable);
        model.addAttribute("date", d);
        model.addAttribute("slot", slot);
        model.addAttribute("milkTypes", MilkType.values());
        model.addAttribute("slots", TimeSlot.values());
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("maxDate", LocalDate.now().plusDays(6));
        model.addAttribute("active", "search");
        return "consumer/search";
    }

    @GetMapping("/farmers/{productId}")
    public String farmer(@PathVariable Long productId, @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date, Model model) {
        LocalDate d = date == null ? LocalDate.now() : date;
        FarmerCard card = searchService.cardFor(productId, d);
        if (card == null) throw new BusinessException("This farmer listing is not available.");
        MilkProduct product = productRepo.findById(productId).orElseThrow();
        model.addAttribute("card", card);
        model.addAttribute("farmerDescription", product.getFarmer().getDescription());
        model.addAttribute("date", d);
        model.addAttribute("slots", TimeSlot.values());
        model.addAttribute("upcoming", availabilityRepo.findByProductAndAvailableDateGreaterThanEqualOrderByAvailableDateAscSlotAsc(product, LocalDate.now()));
        model.addAttribute("reviews", reviews.received(product.getFarmer().getUser()));
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("maxDate", LocalDate.now().plusDays(6));
        model.addAttribute("active", "search");
        return "consumer/farmer";
    }

    @PostMapping("/farmers/{productId}/book")
    public String book(@AuthenticationPrincipal CustomUserDetails me, @PathVariable Long productId,
                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                       @RequestParam TimeSlot slot, @RequestParam BigDecimal quantity, RedirectAttributes ra) {
        Booking b = bookingService.placePickupBooking(me.getUser(), productId, date, slot, quantity);
        ra.addFlashAttribute("success", "Booking placed. The farmer will confirm shortly.");
        return "redirect:/consumer/orders/" + b.getId();
    }

    @GetMapping("/delivery")
    public String deliveryForm(@AuthenticationPrincipal CustomUserDetails me, Model model) {
        ConsumerProfile p = profiles.consumer(me.getUser());
        BigDecimal charge = settings.deliveryCharge();
        BigDecimal commission = com.dairyconnect.util.Money.percentOf(charge, settings.commissionPercent());
        var prices = productRepo.findByActiveTrue().stream().filter(x -> x.getFarmer().getUser().isActive()).collect(Collectors.groupingBy(MilkProduct::getMilkType));
        model.addAttribute("profile", p);
        model.addAttribute("deliveryCharge", charge);
        model.addAttribute("partnerShare", charge.subtract(commission));
        model.addAttribute("platformShare", commission);
        model.addAttribute("cowRange", range(prices.get(MilkType.COW)));
        model.addAttribute("buffaloRange", range(prices.get(MilkType.BUFFALO)));
        model.addAttribute("milkTypes", MilkType.values());
        model.addAttribute("slots", TimeSlot.values());
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("maxDate", LocalDate.now().plusDays(6));
        model.addAttribute("active", "delivery");
        return "consumer/delivery";
    }

    private String range(List<MilkProduct> list) {
        if (list == null || list.isEmpty()) return "No farmers listed yet";
        BigDecimal min = list.stream().map(MilkProduct::getPricePerLitre).min(BigDecimal::compareTo).orElseThrow();
        BigDecimal max = list.stream().map(MilkProduct::getPricePerLitre).max(BigDecimal::compareTo).orElseThrow();
        return min.compareTo(max) == 0 ? "₹" + min.stripTrailingZeros().toPlainString() + " per litre"
                : "₹" + min.stripTrailingZeros().toPlainString() + " to ₹" + max.stripTrailingZeros().toPlainString() + " per litre";
    }

    @PostMapping("/delivery")
    public String requestDelivery(@AuthenticationPrincipal CustomUserDetails me, @RequestParam MilkType milkType,
                                  @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                  @RequestParam TimeSlot slot, @RequestParam BigDecimal quantity, @RequestParam String address,
                                  @RequestParam String pincode, @RequestParam String preferredTime, RedirectAttributes ra) {
        Booking b = bookingService.placeDeliveryRequest(me.getUser(), milkType, date, slot, quantity, address, pincode, preferredTime);
        ra.addFlashAttribute("success", "Delivery request sent to nearby delivery partners.");
        return "redirect:/consumer/orders/" + b.getId();
    }

    @GetMapping("/orders")
    public String orders(@AuthenticationPrincipal CustomUserDetails me, Model model) {
        model.addAttribute("orders", bookingRepo.findByConsumerOrderByCreatedAtDesc(me.getUser()));
        model.addAttribute("active", "orders");
        return "consumer/orders";
    }

    @GetMapping("/orders/{id}")
    public String order(@AuthenticationPrincipal CustomUserDetails me, @PathVariable Long id, Model model) {
        Booking b = bookingService.consumerBooking(me.getUser(), id);
        model.addAttribute("b", b);
        model.addAttribute("payment", paymentRepo.findFirstByBookingAndType(b, PaymentType.ORDER).orElse(null));
        model.addAttribute("reviewedFarmer", b.getFarmer() != null && reviewsContain(b, ReviewTarget.FARMER));
        model.addAttribute("reviewedPartner", b.getDeliveryPartner() != null && reviewsContain(b, ReviewTarget.DELIVERY_PARTNER));
        model.addAttribute("map", b.isPickupDetailsVisibleToConsumer() && b.getFarmer().getLatitude() != null);
        model.addAttribute("active", "orders");
        return "consumer/order";
    }

    private boolean reviewsContain(Booking b, ReviewTarget t) {
        return reviews.given(b.getConsumer()).stream().anyMatch(r -> r.getBooking().getId().equals(b.getId()) && r.getTarget() == t);
    }

    @PostMapping("/orders/{id}/cancel")
    public String cancel(@AuthenticationPrincipal CustomUserDetails me, @PathVariable Long id, RedirectAttributes ra) {
        bookingService.cancelByConsumer(me.getUser(), id);
        ra.addFlashAttribute("success", "Order #" + id + " cancelled.");
        return "redirect:/consumer/orders/" + id;
    }

    @PostMapping("/orders/{id}/review")
    public String review(@AuthenticationPrincipal CustomUserDetails me, @PathVariable Long id, @RequestParam ReviewTarget target,
                         @RequestParam int rating, @RequestParam(required = false) String text, RedirectAttributes ra) {
        reviews.submit(me.getUser(), id, target, rating, text);
        ra.addFlashAttribute("success", "Thanks for your rating!");
        return "redirect:/consumer/orders/" + id;
    }

    @GetMapping("/payments")
    public String payments(@AuthenticationPrincipal CustomUserDetails me, Model model) {
        model.addAttribute("payments", paymentRepo.findByUserOrderByCreatedAtDesc(me.getUser()));
        model.addAttribute("myReviews", reviews.given(me.getUser()));
        model.addAttribute("active", "payments");
        return "consumer/payments";
    }
}
