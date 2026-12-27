package com.dairyconnect.security;

import com.dairyconnect.entity.User;
import com.dairyconnect.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;

/** Logs out a user immediately when Admin deactivates the account (existing sessions would otherwise stay valid). */
public class ActiveUserFilter extends OncePerRequestFilter {
    private final UserRepository users;

    public ActiveUserFilter(UserRepository users) { this.users = users; }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof CustomUserDetails details) {
            boolean ok = users.findById(details.getUser().getId()).map(User::isActive).orElse(false);
            if (!ok) {
                SecurityContextHolder.clearContext();
                HttpSession session = req.getSession(false);
                if (session != null) session.invalidate();
                res.sendRedirect(req.getContextPath() + "/login?error");
                return;
            }
        }
        chain.doFilter(req, res);
    }
}
