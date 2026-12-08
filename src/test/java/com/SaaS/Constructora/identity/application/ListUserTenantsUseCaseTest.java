package com.SaaS.Constructora.identity.application;

import com.SaaS.Constructora.identity.application.ports.MembershipRepository;
import com.SaaS.Constructora.identity.application.ports.TenantRepository;
import com.SaaS.Constructora.identity.domain.Membership;
import com.SaaS.Constructora.identity.domain.Role;
import com.SaaS.Constructora.identity.domain.Tenant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ListUserTenantsUseCaseTest {

    @Mock private MembershipRepository membershipRepository;
    @Mock private TenantRepository tenantRepository;

    @Test
    void listaSoloTenantsConMembresiaActivaOrdenadosPorNombre() {
        UUID userId = UUID.randomUUID();
        UUID idA = UUID.randomUUID();
        UUID idB = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        Membership memberhipsForA = new Membership(UUID.randomUUID(), userId, idA, Role.ADMIN, true, now);
        Membership memberhipsForB = new Membership(UUID.randomUUID(), userId, idB, Role.MEMBER, true, now);
        Tenant tenantA = new Tenant(idA, "Alpha", "alpha", now);
        Tenant tenantB = new Tenant(idB, "Beta", "beta", now);

        when(membershipRepository.findActiveByUserId(userId)).thenReturn(List.of(memberhipsForB, memberhipsForA));
        when(tenantRepository.findAllById(List.of(idB, idA))).thenReturn(List.of(tenantB, tenantA));

        List<UserTenant> result = new ListUserTenantsUseCase(membershipRepository, tenantRepository).list(userId);

        assertThat(result).extracting(UserTenant::name).containsExactly("Alpha", "Beta");
        assertThat(result).extracting(UserTenant::role).containsExactly("ADMIN", "MEMBER");
    }
}
