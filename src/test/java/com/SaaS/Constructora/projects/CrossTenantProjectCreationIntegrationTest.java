package com.SaaS.Constructora.projects;

import com.jayway.jsonpath.JsonPath;
import com.SaaS.Constructora.identity.application.ports.UserRepository;
import com.SaaS.Constructora.identity.domain.Membership;
import com.SaaS.Constructora.identity.domain.Role;
import com.SaaS.Constructora.identity.domain.User;
import com.SaaS.Constructora.shared.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Flujo HTTP de creación de proyectos entre dos empresas: sin selección el
 * proyecto se vincula al tenant propio del usuario, y con selección solo se
 * permite si el usuario tiene membresía activa y el permiso puntual en ese
 * tenant destino.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class CrossTenantProjectCreationIntegrationTest {

    private static final UUID DEMO_TENANT = UUID.fromString("5f2b9c1d-3e47-4a86-9c21-8d4f0a7b5e13");
    private static final UUID DEMO_ADMIN_ID = UUID.fromString("7c4e1f9a-2b58-4d3e-8a17-6f0c9d2e4b81");
    private static final String MEMBER_PASSWORD = "Member123!";

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtService jwtService;

    @BeforeEach
    void limpiaTenantsYUsuariosDeOtrosTests() {
        jdbc.update("DELETE FROM projects WHERE tenant_id <> ?", DEMO_TENANT);
        jdbc.update("DELETE FROM tenants WHERE id <> ?", DEMO_TENANT);
        jdbc.update("DELETE FROM users WHERE id <> ?", DEMO_ADMIN_ID);
    }

    @Test
    void conJwtActivoEnOtraEmpresaDondeEsMemberCreaEnElTenantDelQueEsDueno() throws Exception {
        String demoToken = login("admin@demo.com", "Admin123!");
        Session other = registerCompany();
        addMembership(other.tenantId(), DEMO_ADMIN_ID, Role.MEMBER, false);
        String jwtEnOtraEmpresa = tokenFor(DEMO_ADMIN_ID, other.tenantId(), Role.MEMBER);

        String name = "Proyecto propio desde otra empresa " + UUID.randomUUID();

        mockMvc.perform(post("/api/projects")
                        .header("Authorization", "Bearer " + jwtEnOtraEmpresa)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(projectBody(name, null)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tenantId").value(DEMO_TENANT.toString()))
                .andExpect(jsonPath("$.name").value(name));

        mockMvc.perform(get("/api/projects")
                        .header("Authorization", "Bearer " + demoToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", hasItem(name)));

        mockMvc.perform(get("/api/projects")
                        .header("Authorization", "Bearer " + other.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", not(hasItem(name))));
    }

    @Test
    void memberSinPermisoNoPuedeSeleccionarOtroTenant() throws Exception {
        Session other = registerCompany();
        UUID memberId = createUser(uniqueEmail("miembro"));
        addMembership(DEMO_TENANT, memberId, Role.MEMBER, false);
        addMembership(other.tenantId(), memberId, Role.MEMBER, false);
        String memberToken = tokenFor(memberId, DEMO_TENANT, Role.MEMBER);

        mockMvc.perform(post("/api/projects")
                        .header("Authorization", "Bearer " + memberToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(projectBody("Intento ajeno " + UUID.randomUUID(), other.tenantId())))
                .andExpect(status().isForbidden());
    }

    @Test
    void memberConPermisoPuntualCreaProyectoEnElTenantConcedido() throws Exception {
        Session other = registerCompany();
        UUID memberId = createUser(uniqueEmail("miembro-permiso"));
        addMembership(DEMO_TENANT, memberId, Role.MEMBER, false);
        addMembership(other.tenantId(), memberId, Role.MEMBER, false);
        String memberToken = tokenFor(memberId, DEMO_TENANT, Role.MEMBER);

        mockMvc.perform(post("/api/users/{userId}/cross-tenant-project-creation/enable", memberId)
                        .header("Authorization", "Bearer " + other.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canCreateProjects").value(true));

        String name = "Proyecto concedido " + UUID.randomUUID();

        mockMvc.perform(post("/api/projects")
                        .header("Authorization", "Bearer " + memberToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(projectBody(name, other.tenantId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tenantId").value(other.tenantId().toString()))
                .andExpect(jsonPath("$.name").value(name));

        mockMvc.perform(get("/api/projects")
                        .header("Authorization", "Bearer " + other.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", hasItem(name)));

        // El permiso es por membresía destino: no habilita el tenant del JWT ni otros.
        mockMvc.perform(post("/api/projects")
                        .header("Authorization", "Bearer " + memberToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(projectBody("Otro destino " + UUID.randomUUID(), DEMO_TENANT)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/projects")
                        .header("Authorization", "Bearer " + memberToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(projectBody("Destino inexistente " + UUID.randomUUID(), UUID.randomUUID())))
                .andExpect(status().isForbidden());
    }

    @Test
    void elPermisoPuedeRevocarseYDejaDeAplicar() throws Exception {
        Session other = registerCompany();
        UUID memberId = createUser(uniqueEmail("miembro-revocado"));
        addMembership(DEMO_TENANT, memberId, Role.MEMBER, false);
        addMembership(other.tenantId(), memberId, Role.MEMBER, true);
        String memberToken = tokenFor(memberId, DEMO_TENANT, Role.MEMBER);

        mockMvc.perform(post("/api/users/{userId}/cross-tenant-project-creation/disable", memberId)
                        .header("Authorization", "Bearer " + other.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canCreateProjects").value(false));

        mockMvc.perform(post("/api/projects")
                        .header("Authorization", "Bearer " + memberToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(projectBody("Tras revocar " + UUID.randomUUID(), other.tenantId())))
                .andExpect(status().isForbidden());
    }

    @Test
    void unAdminConDosEmpresasPropiasSinSeleccionRecibe409() throws Exception {
        String demoToken = login("admin@demo.com", "Admin123!");
        UUID secondTenant = UUID.randomUUID();
        jdbc.update("""
                        INSERT INTO tenants (id, name, slug, owner_user_id)
                        VALUES (?, ?, ?, ?)
                        """,
                secondTenant, "Segunda Propia " + secondTenant,
                "segunda-propia-" + secondTenant.toString().substring(0, 8), DEMO_ADMIN_ID);
        addMembership(secondTenant, DEMO_ADMIN_ID, Role.ADMIN, false);

        mockMvc.perform(post("/api/projects")
                        .header("Authorization", "Bearer " + demoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(projectBody("Sin seleccionar " + UUID.randomUUID(), null)))
                .andExpect(status().isConflict());
    }

    @Test
    void elAdminPuedeSeleccionarUnaDeSusEmpresasPropias() throws Exception {
        String demoToken = login("admin@demo.com", "Admin123!");
        UUID secondTenant = UUID.randomUUID();
        jdbc.update("""
                        INSERT INTO tenants (id, name, slug, owner_user_id)
                        VALUES (?, ?, ?, ?)
                        """,
                secondTenant, "Segunda Propia " + secondTenant,
                "segunda-propia-" + secondTenant.toString().substring(0, 8), DEMO_ADMIN_ID);
        addMembership(secondTenant, DEMO_ADMIN_ID, Role.ADMIN, false);

        String name = "Elegida " + UUID.randomUUID();

        mockMvc.perform(post("/api/projects")
                        .header("Authorization", "Bearer " + demoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(projectBody(name, secondTenant)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tenantId").value(secondTenant.toString()))
                .andExpect(jsonPath("$.name").value(name));
    }

    private String login(String email, String password) throws Exception {
        String body = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }

    private Session registerCompany() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String body = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"companyName\":\"Constructora " + suffix + "\","
                                + "\"taxId\":\"NIT-" + suffix + "\","
                                + "\"address\":\"Calle Prueba 123\","
                                + "\"adminFullName\":\"Admin Prueba\","
                                + "\"adminEmail\":\"admin-" + suffix + "@prueba.com\","
                                + "\"adminPassword\":\"Secreta123!\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return new Session(
                JsonPath.read(body, "$.accessToken"),
                UUID.fromString(JsonPath.read(body, "$.tenant.id")));
    }

    private UUID createUser(String email) {
        UUID userId = UUID.randomUUID();
        jdbc.update("""
                        INSERT INTO users (id, email, full_name, password_hash, active)
                        VALUES (?, ?, ?, ?, TRUE)
                        """,
                userId, email, "Miembro " + email, passwordEncoder.encode(MEMBER_PASSWORD));
        return userId;
    }

    private void addMembership(UUID tenantId, UUID userId, Role role, boolean canCreateProjects) {
        jdbc.update("""
                        INSERT INTO memberships (id, user_id, tenant_id, role, active, can_create_projects)
                        VALUES (?, ?, ?, ?, TRUE, ?)
                        """,
                UUID.randomUUID(), userId, tenantId, role.name(), canCreateProjects);
    }

    private String tokenFor(UUID userId, UUID tenantId, Role role) {
        User user = userRepository.findById(userId).orElseThrow();
        Membership membership = new Membership(UUID.randomUUID(), userId, tenantId, role, true,
                LocalDateTime.now());
        return jwtService.generateToken(user, membership);
    }

    private static String projectBody(String name, UUID targetTenantId) {
        String target = targetTenantId == null ? "" : ",\"targetTenantId\":\"" + targetTenantId + "\"";
        return "{\"name\":\"" + name + "\",\"clientName\":\"Inmobiliaria XYZ\","
                + "\"location\":\"Tuluá, Valle del Cauca\"" + target + "}";
    }

    private static String uniqueEmail(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8) + "@prueba.com";
    }

    private record Session(String token, UUID tenantId) { }
}
