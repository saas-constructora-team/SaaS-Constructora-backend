package com.SaaS.Constructora.identity.interfaces;

import com.SaaS.Constructora.identity.application.AcceptInvitationCommand;
import com.SaaS.Constructora.identity.application.AcceptInvitationUseCase;
import com.SaaS.Constructora.identity.application.AuthenticationResult;
import com.SaaS.Constructora.identity.application.GoogleAuthCommand;
import com.SaaS.Constructora.identity.application.GoogleAuthResult;
import com.SaaS.Constructora.identity.application.GoogleAuthUseCase;
import com.SaaS.Constructora.identity.application.InvitationQueryService;
import com.SaaS.Constructora.identity.application.LoginCommand;
import com.SaaS.Constructora.identity.application.LoginUseCase;
import com.SaaS.Constructora.identity.application.RegisterTenantCommand;
import com.SaaS.Constructora.identity.application.RegisterTenantResult;
import com.SaaS.Constructora.identity.application.RegisterTenantUseCase;
import com.SaaS.Constructora.identity.application.RequestPasswordResetUseCase;
import com.SaaS.Constructora.identity.application.ResetPasswordUseCase;
import com.SaaS.Constructora.identity.application.SwitchTenantUseCase;
import com.SaaS.Constructora.identity.interfaces.dto.AcceptInvitationRequest;
import com.SaaS.Constructora.identity.interfaces.dto.ForgotPasswordRequest;
import com.SaaS.Constructora.identity.interfaces.dto.GoogleAuthRequest;
import com.SaaS.Constructora.identity.interfaces.dto.GoogleAuthResponse;
import com.SaaS.Constructora.identity.interfaces.dto.InvitationPreviewResponse;
import com.SaaS.Constructora.identity.interfaces.dto.LoginRequest;
import com.SaaS.Constructora.identity.interfaces.dto.LoginResponse;
import com.SaaS.Constructora.identity.interfaces.dto.MessageResponse;
import com.SaaS.Constructora.identity.interfaces.dto.RegisterTenantRequest;
import com.SaaS.Constructora.identity.interfaces.dto.RegisterTenantResponse;
import com.SaaS.Constructora.identity.interfaces.dto.ResetPasswordRequest;
import com.SaaS.Constructora.identity.interfaces.dto.SwitchTenantRequest;
import com.SaaS.Constructora.shared.security.AuthenticatedUser;
import com.SaaS.Constructora.shared.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
class AuthController {

    private final LoginUseCase loginUseCase;
    private final RegisterTenantUseCase registerTenantUseCase;
    private final GoogleAuthUseCase googleAuthUseCase;
    private final RequestPasswordResetUseCase requestPasswordResetUseCase;
    private final ResetPasswordUseCase resetPasswordUseCase;
    private final AcceptInvitationUseCase acceptInvitationUseCase;
    private final InvitationQueryService invitationQueryService;
    private final SwitchTenantUseCase switchTenantUseCase;
    private final String googleClientId;

    AuthController(LoginUseCase loginUseCase, RegisterTenantUseCase registerTenantUseCase,
                   GoogleAuthUseCase googleAuthUseCase,
                   RequestPasswordResetUseCase requestPasswordResetUseCase,
                   ResetPasswordUseCase resetPasswordUseCase,
                   AcceptInvitationUseCase acceptInvitationUseCase,
                   InvitationQueryService invitationQueryService,
                   SwitchTenantUseCase switchTenantUseCase,
                   @Value("${google.client-id:}") String googleClientId) {
        this.loginUseCase = loginUseCase;
        this.registerTenantUseCase = registerTenantUseCase;
        this.googleAuthUseCase = googleAuthUseCase;
        this.requestPasswordResetUseCase = requestPasswordResetUseCase;
        this.resetPasswordUseCase = resetPasswordUseCase;
        this.acceptInvitationUseCase = acceptInvitationUseCase;
        this.invitationQueryService = invitationQueryService;
        this.switchTenantUseCase = switchTenantUseCase;
        this.googleClientId = googleClientId;
    }

    @PostMapping("/login")
    ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthenticationResult result = loginUseCase.login(
                new LoginCommand(request.email(), request.password()));
        return ResponseEntity.ok(LoginResponse.from(
                result.accessToken(), result.expiresInSeconds(), result.user(), result.membership()));
    }

    /** Emite un JWT para otra empresa donde la cuenta tenga membresía activa. */
    @PostMapping("/switch-tenant")
    ResponseEntity<LoginResponse> switchTenant(@CurrentUser AuthenticatedUser user,
                                               @Valid @RequestBody SwitchTenantRequest request) {
        AuthenticationResult result = switchTenantUseCase.switchTenant(
                user == null ? null : user.userId(), request.tenantId());
        return ResponseEntity.ok(LoginResponse.from(
                result.accessToken(), result.expiresInSeconds(), result.user(), result.membership()));
    }

    @PostMapping("/register")
    ResponseEntity<RegisterTenantResponse> register(@Valid @RequestBody RegisterTenantRequest request) {
        RegisterTenantResult result = registerTenantUseCase.register(new RegisterTenantCommand(
                request.companyName(), request.tradeName(), request.taxId(), request.contactPhone(),
                request.address(), request.companyEmail(), request.adminFullName(),
                request.adminEmail(), request.adminPassword()));
        return ResponseEntity.status(HttpStatus.CREATED).body(RegisterTenantResponse.from(
                result.accessToken(), result.expiresInSeconds(), result.tenant(),
                result.admin(), result.membership()));
    }

    /**
     * Expone el client-id público de Google para que el frontend inicialice
     * Google Identity Services sin hallarlo en variables de entorno. El valor
     * no es un secreto (aparece en la consola de Google y en el propio ID token).
     * Si no está configurado, devuelve una cadena vacía y el frontend oculta
     * el botón de Google.
     */
    @GetMapping("/google/client-id")
    ResponseEntity<Map<String, String>> googleClientId() {
        return ResponseEntity.ok(Map.of("clientId", googleClientId == null ? "" : googleClientId));
    }

    // HU-01: inicio de sesión o alta con Google. 200 si la cuenta ya existía,
    // 201 si en esta misma petición se creó la empresa + usuario.
    @PostMapping("/google")
    ResponseEntity<GoogleAuthResponse> google(@Valid @RequestBody GoogleAuthRequest request) {
        GoogleAuthResult result = googleAuthUseCase.authenticate(
                new GoogleAuthCommand(request.idToken(), request.companyName()));
        GoogleAuthResponse response = GoogleAuthResponse.from(
                result.accessToken(), result.expiresInSeconds(), result.newUser(),
                result.tenant(), result.user(), result.membership());
        return ResponseEntity.status(response.newUser() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(response);
    }

    // HU-13: responde 200 siempre, exista o no el email (anti user-enumeration)
    @PostMapping("/forgot-password")
    ResponseEntity<MessageResponse> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        requestPasswordResetUseCase.request(request.email());
        return ResponseEntity.ok(new MessageResponse(
                "Si el correo está registrado, recibirás un enlace para restablecer tu contraseña."));
    }

    @PostMapping("/reset-password")
    ResponseEntity<MessageResponse> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        resetPasswordUseCase.reset(request.token(), request.newPassword());
        return ResponseEntity.ok(new MessageResponse("Contraseña actualizada correctamente."));
    }

    /** Previsualización pública de una invitación (sin autenticación). */
    @GetMapping("/invitations/{token}")
    ResponseEntity<InvitationPreviewResponse> previewInvitation(@PathVariable String token) {
        return ResponseEntity.ok(
                InvitationPreviewResponse.from(invitationQueryService.preview(token)));
    }

    /** Acepta la invitación y devuelve una sesión del tenant invitado. */
    @PostMapping("/invitations/accept")
    ResponseEntity<LoginResponse> acceptInvitation(
            @Valid @RequestBody AcceptInvitationRequest request) {
        AuthenticationResult result = acceptInvitationUseCase.accept(
                new AcceptInvitationCommand(request.token(), request.password()));
        return ResponseEntity.ok(LoginResponse.from(
                result.accessToken(), result.expiresInSeconds(), result.user(), result.membership()));
    }
}
