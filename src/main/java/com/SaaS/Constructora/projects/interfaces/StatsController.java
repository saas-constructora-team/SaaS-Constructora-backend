package com.SaaS.Constructora.projects.interfaces;

import com.SaaS.Constructora.projects.application.StatsService;
import com.SaaS.Constructora.shared.security.AuthenticatedUser;
import com.SaaS.Constructora.shared.security.CurrentUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Estadísticas de solo lectura. La empresa y la visibilidad se toman del JWT;
 * el parámetro `projectId` es opcional y se valida contra el mismo servicio
 * que usa el tablero, de modo que un MEMBER nunca vea un proyecto ajeno.
 */
@RestController
@RequestMapping("/api/stats")
class StatsController {

    private final StatsService service;

    StatsController(StatsService service) {
        this.service = service;
    }

    @GetMapping
    StatsResponse get(@CurrentUser AuthenticatedUser user,
                      @RequestParam(required = false) UUID projectId) {
        return service.get(user.tenantId(), user.userId(), user.role(), projectId);
    }
}
