package com.SaaS.Constructora.projects.interfaces;

import com.SaaS.Constructora.projects.application.ProjectAccessUseCase;
import com.SaaS.Constructora.shared.security.AuthenticatedUser;
import com.SaaS.Constructora.shared.security.CurrentUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Acceso global del usuario autenticado: empresas, capacidades y proyectos. */
@RestController
@RequestMapping("/api/projects")
public class ProjectAccessController {

    private final ProjectAccessUseCase useCase;

    public ProjectAccessController(ProjectAccessUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/access")
    public AccessResponse access(@CurrentUser AuthenticatedUser user) {
        return useCase.get(user.userId());
    }
}
