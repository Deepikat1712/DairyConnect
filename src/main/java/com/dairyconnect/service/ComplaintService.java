package com.dairyconnect.service;

import com.dairyconnect.entity.*;
import com.dairyconnect.exception.BusinessException;
import com.dairyconnect.repository.ComplaintRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ComplaintService {
    private final ComplaintRepository repo;
    private final NotificationService notifications;

    @Transactional
    public void submit(User user, String subject, String description) {
        if (subject == null || subject.isBlank() || subject.length() > 150) throw new BusinessException("Enter a subject of up to 150 characters.");
        if (description == null || description.trim().length() < 10 || description.length() > 2000)
            throw new BusinessException("Describe the problem in 10 to 2000 characters.");
        Complaint c = new Complaint();
        c.setUser(user);
        c.setSubject(subject.trim());
        c.setDescription(description.trim());
        repo.save(c);
    }

    @Transactional(readOnly = true)
    public List<Complaint> forUser(User user) { return repo.findByUserOrderByCreatedAtDesc(user); }

    @Transactional(readOnly = true)
    public List<Complaint> all() { return repo.findAllByOrderByCreatedAtDesc(); }

    @Transactional
    public void resolve(Long id, String response) {
        Complaint c = repo.findById(id).orElseThrow(() -> new BusinessException("Complaint not found."));
        if (response == null || response.isBlank()) throw new BusinessException("Write a response before resolving.");
        if (response.length() > 1000) throw new BusinessException("Response can have at most 1000 characters.");
        c.setStatus(ComplaintStatus.RESOLVED);
        c.setAdminResponse(response.trim());
        repo.save(c);
        notifications.notify(c.getUser(), "Your complaint \"" + c.getSubject() + "\" was resolved.", "/complaints");
    }
}
