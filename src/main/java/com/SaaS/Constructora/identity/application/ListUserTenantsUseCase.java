package com.SaaS.Constructora.identity.application;

import com.SaaS.Constructora.identity.application.ports.MembershipRepository;
import com.SaaS.Constructora.identity.application.ports.TenantRepository;
import com.SaaS.Constructora.identity.domain.Membership;
import com.SaaS.Constructora.identity.domain.Tenant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ListUserTenantsUseCase {

    private final MembershipRepository membershipRepository;
    private final TenantRepository tenantRepository;

    public ListUserTenantsUseCase(MembershipRepository membershipRepository, TenantRepository tenantRepository) {
        this.membershipRepository = membershipRepository;
        this.tenantRepository = tenantRepository;
    }

    @Transactional(readOnly = true)
    public List<UserTenant> list(UUID userId) {
        List<Membership> memberships = membershipRepository.findActiveByUserId(userId);
        if (memberships.isEmpty()) {
            return List.of();
        }
        Map<UUID, Tenant> tenantsById = tenantRepository.findAllById(
                        memberships.stream().map(Membership::getTenantId).toList())
                .stream()
                .collect(Collectors.toMap(Tenant::getId, Function.identity()));

        return memberships.stream()
                .map(m -> {
                    Tenant tenant = tenantsById.get(m.getTenantId());
                    return tenant == null ? null : UserTenant.from(tenant, m);
                })
                .filter(t -> t != null)
                .sorted(Comparator.comparing(UserTenant::name, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }
}
