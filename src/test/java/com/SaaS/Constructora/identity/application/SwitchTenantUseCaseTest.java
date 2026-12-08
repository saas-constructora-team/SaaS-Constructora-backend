package com.SaaS.Constructora.identity.application;

import com.SaaS.Constructora.identity.application.ports.MembershipRepository;
import com.SaaS.Constructora.identity.application.ports.UserRepository;
import com.SaaS.Constructora.identity.domain.Membership;
import com.SaaS.Constructora.identity.domain.Role;
import com.SaaS.Constructora.identity.domain.User;
import com.SaaS.Constructora.shared.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SwitchTenantUseCaseTest {

    @Mock private UserRepository userRepository;
    @Mock private MembershipRepository membershipRepository;
    @Mock private JwtService jwtService;

    private SwitchTenantUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new SwitchTenantUseCase(userRepository, membershipRepository, jwtService);
    }

    @Test
    void switchConMembresiaActivaEmiteJwtDelTenantDestino() {
        UUID userId = UUID.randomUUID();
        UUID tenantId = UUID.randomUUID();
        User user = new User(userId, "u@test.com", "User", "hash", true, LocalDateTime.now());
        Membership membership = new Membership(UUID.randomUUID(), userId, tenantId, Role.ADMIN, true, LocalDateTime.now());

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(membershipRepository.findActiveByUserIdAndTenantId(userId, tenantId)).thenReturn(Optional.of(membership));
        when(jwtService.generateToken(user, membership)).thenReturn("jwt-switched");
        when(jwtService.getTokenTtlSeconds()).thenReturn(3600L);

        AuthenticationResult result = useCase.switchTenant(userId, tenantId);

        assertThat(result.accessToken()).isEqualTo("jwt-switched");
        assertThat(result.membership().getTenantId()).isEqualTo(tenantId);
        assertThat(result.membership().getRole()).isEqualTo(Role.ADMIN);
        verify(jwtService).generateToken(user, membership);
    }

    @Test
    void switchSinMembresiaActivaFallaCon403() {
        UUID userId = UUID.randomUUID();
        UUID tenantId = UUID.randomUUID();
        User user = new User(userId, "u@test.com", "User", "hash", true, LocalDateTime.now());
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(membershipRepository.findActiveByUserIdAndTenantId(userId, tenantId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.switchTenant(userId, tenantId))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode().value()).isEqualTo(403));
    }
}
