package com.dairyconnect.service;

import com.dairyconnect.entity.Notification;
import com.dairyconnect.entity.User;
import com.dairyconnect.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {
    private final NotificationRepository repo;

    @Transactional
    public void notify(User user, String message, String link) {
        if (user == null) return;
        Notification n = new Notification();
        n.setUser(user);
        n.setMessage(message);
        n.setLink(link);
        repo.save(n);
    }

    @Transactional(readOnly = true)
    public List<Notification> latest(User user) { return repo.findTop50ByUserOrderByCreatedAtDesc(user); }

    @Transactional
    public void markAllRead(User user) {
        List<Notification> unread = repo.findByUserAndSeenFalse(user);
        unread.forEach(n -> n.setSeen(true));
        repo.saveAll(unread);
    }
}
