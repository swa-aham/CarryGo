package com.carrygo.service;

import com.carrygo.entity.User;
import com.carrygo.exception.ApiException;
import com.carrygo.enums.RoleName;
import com.carrygo.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class CurrentUserService {
    private final UserRepository users;

    public CurrentUserService(UserRepository users) { this.users = users; }

    public User require() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getPrincipal())) {
            throw ApiException.unauthorized("Authentication is required");
        }
        return users.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> ApiException.unauthorized("Authenticated account no longer exists"));
    }

    public void requireOwner(User owner) {
        if (!require().getId().equals(owner.getId())) {
            throw ApiException.forbidden("You do not have permission to access this resource");
        }
    }

    public User requireRole(RoleName role) {
        User user = require();
        if (!user.getRoleNames().contains(role)) {
            throw ApiException.forbidden("This action requires the " + role + " role");
        }
        return user;
    }
}
