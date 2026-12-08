package com.SaaS.Constructora.identity.application;

import com.SaaS.Constructora.identity.application.ports.MembershipRepository;
import com.SaaS.Constructora.identity.application.ports.UserRepository;
import com.SaaS.Constructora.identity.domain.Membership;
import com.SaaS.Constructora.identity.domain.User;
import com.SaaS.Constructora.shared.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
public class SwitchTenantUseCase {

    private final UserRepository userRepository;
    private final MembershipRepository membershipRepository;
    private final JwtService jwtService;

    public SwitchTenantUseCase(UserRepository userRepository, MembershipRepository membershipRepository,
                               JwtService jwtService) {
        this.userRepository = userRepository;
        this.membershipRepository = membershipRepository;
        this.jwtService = jwtService;
    }

    @Transactional(readOnly = true)
    public AuthenticationResult switchTenant(UUID userId, UUID targetTenantId) {
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Se requiere autenticación");
        }
        if (targetTenantId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La empresa es obligatoria");
        }
        User user = userRepository.findById(userId)
                .filter(User::canAuthenticate)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales inválidas"));
        Membership membership = membershipRepository.findActiveByUserIdAndTenantId(userId, targetTenantId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "No tiene membresía activa en esta empresa"));

        String token = jwtService.generateToken(user, membership);
        return new AuthenticationResult(token, jwtService.getTokenTtlSeconds(), user, membership);
    }
}
