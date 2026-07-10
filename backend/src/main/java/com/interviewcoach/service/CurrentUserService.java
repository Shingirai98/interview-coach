package com.interviewcoach.service;

import com.interviewcoach.domain.AppUser;
import com.interviewcoach.repo.AppUserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * v1 is single-user (spec §1 non-goals): every request acts as the first
 * app_user row, which the seed importer guarantees exists.
 */
@Service
public class CurrentUserService {

    private final AppUserRepository users;

    public CurrentUserService(AppUserRepository users) {
        this.users = users;
    }

    @Transactional
    public AppUser currentUser() {
        return users.findFirstByOrderByIdAsc().orElseGet(() -> {
            AppUser user = new AppUser();
            user.setDisplayName("Learner");
            return users.save(user);
        });
    }
}
