package com.SaaS.Constructora.sitelog.application;

import com.SaaS.Constructora.shared.events.ProjectChanged;
import com.SaaS.Constructora.shared.events.ProjectStageDeleted;
import com.SaaS.Constructora.sitelog.application.ports.SiteLogRecordRepository;
import com.SaaS.Constructora.sitelog.domain.SiteLogRecord;
import com.SaaS.Constructora.sitelog.domain.SiteLogStatus;
import com.SaaS.Constructora.sitelog.domain.SiteLogType;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Deja constancia en la bitácora de la obra cuando se elimina una etapa con
 * tareas terminadas. Reacciona AFTER_COMMIT, en su propia transacción.
 */
@Component
public class StageDeletionSiteLogListener {

    private static final int WHAT_MAX = 500;
    private static final int LOCATION_MAX = 300;

    private final SiteLogRecordRepository repository;
    private final ApplicationEventPublisher events;

    public StageDeletionSiteLogListener(SiteLogRecordRepository repository,
                                        ApplicationEventPublisher events) {
        this.repository = repository;
        this.events = events;
    }

    @ApplicationModuleListener
    public void on(ProjectStageDeleted event) {
        LocalDateTime now = LocalDateTime.now();
        int count = event.deletedTaskTitles().size();
        String what = "Se eliminó la etapa «" + event.stageName() + "» con " + count
                + (count == 1 ? " tarea terminada" : " tareas terminadas");
        String how = "Eliminación de la etapa y de sus tareas terminadas: "
                + String.join(", ", event.deletedTaskTitles());
        SiteLogRecord record = new SiteLogRecord(
                UUID.randomUUID(), event.tenantId(), event.projectId(),
                SiteLogType.NOVEDAD, SiteLogStatus.RESUELTO,
                truncate(what, WHAT_MAX), how, event.occurredAt(),
                truncate("Etapa «" + event.stageName() + "»", LOCATION_MAX),
                null, event.actorUserId(), null, now, now);
        SiteLogRecord saved = repository.save(record);
        events.publishEvent(ProjectChanged.of(event.tenantId(), event.projectId(),
                ProjectChanged.SITE_LOG, saved.id(), event.actorUserId()));
    }

    private static String truncate(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max);
    }
}
