package com.carrygo.service;

import com.carrygo.entity.Role;
import com.carrygo.enums.RoleName;
import com.carrygo.repository.RoleRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class RoleSeeder implements ApplicationRunner {
    private final RoleRepository roles;

    public RoleSeeder(RoleRepository roles) { this.roles = roles; }

    @Override @Transactional
    public void run(ApplicationArguments arguments) {
        for (RoleName name : RoleName.values()) {
            if (roles.findByName(name).isEmpty()) {
                Role role = new Role();
                role.setName(name);
                roles.save(role);
            }
        }
    }
}
