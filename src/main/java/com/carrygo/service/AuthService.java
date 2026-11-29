package com.carrygo.service;

import com.carrygo.dto.ApiDtos.AuthResponse;
import com.carrygo.dto.ApiDtos.LoginRequest;
import com.carrygo.dto.ApiDtos.RegisterRequest;
import com.carrygo.dto.ApiDtos.UserResponse;
import com.carrygo.entity.Role;
import com.carrygo.entity.User;
import com.carrygo.enums.RoleName;
import com.carrygo.exception.ApiException;
import com.carrygo.mapper.ApiMapper;
import com.carrygo.repository.RoleRepository;
import com.carrygo.repository.UserRepository;
import com.carrygo.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.LinkedHashSet;
import java.util.Set;

@Service
public class AuthService {
    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(UserRepository users, RoleRepository roles, PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager, JwtService jwtService) {
        this.users = users;
        this.roles = roles;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) throw ApiException.conflict("An account with this email already exists");
        Set<RoleName> requestedRoles = new LinkedHashSet<>();
        if (request.roles() != null) requestedRoles.addAll(request.roles());
        if (request.role() != null) requestedRoles.add(request.role());
        if (requestedRoles.isEmpty()) requestedRoles.add(RoleName.SENDER);
        if (requestedRoles.contains(RoleName.ADMIN)) {
            throw ApiException.badRequest("Administrator accounts cannot be self-registered");
        }
        User user = new User();
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setPhone(request.phone());
        for (RoleName roleName : requestedRoles) {
            Role role = roles.findByName(roleName)
                    .orElseThrow(() -> new IllegalStateException("Required role is not seeded"));
            user.getRoles().add(role);
        }
        user = users.save(user);
        return authResponse(user);
    }

    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        try {
            authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, request.password()));
        } catch (BadCredentialsException exception) {
            throw ApiException.unauthorized("Invalid email or password");
        } catch (AuthenticationServiceException exception) {
            throw ApiException.unauthorized("Unable to authenticate account");
        } catch (AuthenticationException exception) {
            throw ApiException.unauthorized("Invalid email or password");
        }
        User user = users.findByEmailIgnoreCase(email).orElseThrow(() -> ApiException.unauthorized("Invalid email or password"));
        return authResponse(user);
    }

    private AuthResponse authResponse(User user) {
        UserResponse response = ApiMapper.user(user);
        return new AuthResponse(jwtService.generateToken(user.getEmail()), "Bearer", jwtService.getExpirationMs(), response);
    }
}
