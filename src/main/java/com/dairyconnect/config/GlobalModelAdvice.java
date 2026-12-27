package com.dairyconnect.config;

import com.dairyconnect.entity.User;
import com.dairyconnect.repository.NotificationRepository;
import com.dairyconnect.repository.UserRepository;
import com.dairyconnect.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Adds the logged-in user and unread notification count to every page. */
@ControllerAdvice
@RequiredArgsConstructor
public class GlobalModelAdvice {
    private final UserRepository users;
    private final NotificationRepository notifications;

    @ModelAttribute
    public void addCommon(Model model) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof CustomUserDetails details) {
            User u = users.findById(details.getUser().getId()).orElse(details.getUser());
            model.addAttribute("currentUser", u);
            model.addAttribute("unreadCount", notifications.countByUserAndSeenFalse(u));
        }
    }
}
