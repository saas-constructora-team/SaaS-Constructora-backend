# Graph Report - SaaS-Constructora-backend  (2026-11-28)

## Corpus Check
- 348 files · ~77,219 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 9 file(s) not represented in the graph (top: (none) 5, .properties 2, .example 1)

## Summary
- 2828 nodes · 9956 edges · 137 communities (59 shown, 78 thin omitted)
- Extraction: 86% EXTRACTED · 14% INFERRED · 0% AMBIGUOUS · INFERRED: 1439 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `4bae23f7`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- Worker
- Membership
- TaskStatus
- .create
- ProjectStage
- UserSummary
- AuthControllerTest.java
- PasswordResetToken
- org.springframework.context.annotation.Bean
- ProjectArea
- users
- org.junit.jupiter.api.Test
- EmailSendResult
- .update
- notblank
- ProjectAuthorizationIntegrationTest
- ProjectAssignmentDelegationTest
- User
- ProjectAssignmentIntegrationTest
- ProjectStageIntegrationTest
- ProjectServiceTest
- UserRepositoryAdapter
- ProjectTenantIntegrationTest
- SiteLogRecordService
- GoogleTokenVerifierClient
- MembershipInvitation
- TenantJpaEntity
- MembershipValidationFilter.java
- AuditLog
- BudgetRange
- ProjectAssignmentDelegationIntegrationTest
- MembershipJpaEntity
- V2__create_event_publication.sql
- com.SaaS:Constructora
- Role
- Membership
- MembershipRepository
- .create
- Project
- package.json
- Backend Guidelines (`saas-backend`)
- DocumentService
- ProjectServiceTest.java
- ExternalIdentity
- V13__create_workers.sql
- ProjectStageService.java
- .from
- AuthController.java
- V14__create_worker_positions.sql
- org.hibernate.annotations.Filter
- NeonJdbcConfig.java
- ProjectService
- Document
- TaskAreaDetails
- S3ObjectStorageAdapterTest.java
- PersonnelServiceTest.java
- ProjectAssignmentRepositoryAdapter
- TaskIntegrationTest
- ObjectStoragePort
- ProjectRole
- org.springframework.web.bind.annotation.GetMapping
- .create
- FilePolicy
- DocumentRepositoryAdapter
- projects
- DocumentServiceTest
- AuthenticatedUser
- .verify
- AreaDetailsRequest
- TaskService
- ProjectController.java
- RealtimeSubscriptionRegistry
- FilePolicyTest.java
- TaskServiceTest.java
- GlobalExceptionHandler.java
- SiteLogEntry
- org.springframework.context.annotation.Configuration
- DocumentIntegrationTest
- .reset
- WorkerPosition
- AuditIntegrationTest
- ProjectStageService
- StageColor
- org.springframework.web.bind.annotation.RequestMapping
- ProjectProgressIntegrationTest
- DocumentRepository
- .findActiveByUserIdAndTenantId
- ResendEmailSender
- .listaLasTareasConEstadoAreaYUsuariosResueltos
- org.springframework.stereotype.Repository
- SiteLogRecordIntegrationTest
- DocumentService.java
- .create
- SecurityConfig.java
- V23__create_audit_log.sql
- Despliegue
- InvitationPreview
- UserJpaEntity
- CurrentUserArgumentResolver.java
- ProjectProgressService
- org.springframework.security.oauth2.jwt.Jwt
- .updateProfile
- Guía de desarrollo
- .isDelivered
- .handleUnexpected
- V29__create_site_log.sql
- GoogleTokenVerifier
- .associate
- V31__create_site_log_records.sql
- MembershipValidationFilterDatabaseTest

## God Nodes (most connected - your core abstractions)
1. `Role` - 125 edges
2. `AuthenticatedUser` - 104 edges
3. `Membership` - 92 edges
4. `ProjectService` - 68 edges
5. `MembershipRepository` - 64 edges
6. `User` - 63 edges
7. `ProjectAssignment` - 61 edges
8. `UserRepository` - 56 edges
9. `Project` - 56 edges
10. `UserSummary` - 48 edges

## Surprising Connections (you probably didn't know these)
- `Base de datos` --references--> `NeonJdbcConfig`  [INFERRED]
  README.md → src/main/java/com/SaaS/Constructora/shared/config/NeonJdbcConfig.java
- `AuditQueryService` --references--> `AuditLogRepository`  [EXTRACTED]
  src/main/java/com/SaaS/Constructora/audit/application/AuditQueryService.java → src/main/java/com/SaaS/Constructora/audit/application/ports/AuditLogRepository.java
- `AuditEventListener` --references--> `AuditLogRepository`  [EXTRACTED]
  src/main/java/com/SaaS/Constructora/audit/infrastructure/AuditEventListener.java → src/main/java/com/SaaS/Constructora/audit/application/ports/AuditLogRepository.java
- `DocumentService` --references--> `DocumentRepository`  [EXTRACTED]
  src/main/java/com/SaaS/Constructora/documents/application/DocumentService.java → src/main/java/com/SaaS/Constructora/documents/application/ports/DocumentRepository.java
- `DocumentService` --implements--> `DocumentTenantPort`  [EXTRACTED]
  src/main/java/com/SaaS/Constructora/documents/application/DocumentService.java → src/main/java/com/SaaS/Constructora/documents/application/ports/DocumentTenantPort.java

## Import Cycles
- None detected.

## Communities (137 total, 78 thin omitted)

### Community 0 - "Worker"
Cohesion: 0.09
Nodes (9): DocumentType, FOREIGN_ID, IDENTITY_CARD, NATIONAL_ID, OTHER, PASSPORT, Worker, InviteWorkerRequest (+1 more)

### Community 1 - "Membership"
Cohesion: 0.07
Nodes (3): InvitationIssued, Membership, UserProfileResponse

### Community 5 - "UserSummary"
Cohesion: 0.17
Nodes (4): PermissionManagementUseCase, UserQueryService, UserSummary, UserResponse

### Community 7 - "PasswordResetToken"
Cohesion: 0.11
Nodes (4): PasswordResetToken, PasswordResetTokenJpaEntity, PasswordResetTokenJpaRepository, PasswordResetTokenRepositoryAdapter

### Community 8 - "org.springframework.context.annotation.Bean"
Cohesion: 0.11
Nodes (6): PasswordConfig, FakeStorageConfig, InvitationIntegrationTest, TestEmailConfig, FakeGoogleTokenVerifier, TestEmailConfig

### Community 10 - "ProjectArea"
Cohesion: 0.08
Nodes (6): ProjectAreaService, ProjectArea, ProjectAreaController, ProjectAreaResponse, UpdateProjectAreaRequest, ProjectAreaServiceTest

### Community 11 - "users"
Cohesion: 0.11
Nodes (23): idx_membership_invitations_email, idx_membership_invitations_expires, idx_membership_invitations_membership, idx_membership_invitations_tenant, idx_memberships_tenant_status, membership_invitations, idx_tenants_owner_user_id, uq_users_username_lower (+15 more)

### Community 12 - "org.junit.jupiter.api.Test"
Cohesion: 0.08
Nodes (3): FilePolicyTest, AuthControllerTest, LoginIntegrationTest

### Community 13 - "EmailSendResult"
Cohesion: 0.19
Nodes (4): EmailSendResult, SmtpEmailSender, RecordingInvitationEmailSender, RecordingEmailSender

### Community 19 - "User"
Cohesion: 0.08
Nodes (7): AuthenticationResult, GoogleAuthResult, CompanyIdentity, RegisterTenantResult, Tenant, User, TenantResponse

### Community 21 - "ProjectStageIntegrationTest"
Cohesion: 0.26
Nodes (3): ProjectStageIntegrationTest, Session, StageRef

### Community 25 - "SiteLogRecordService"
Cohesion: 0.07
Nodes (17): UserQueryPort, SiteLogRecordRepository, SiteLogRecordService, SiteLogRecord, SiteLogStatus, ABIERTO, EN_PROCESO, RESUELTO (+9 more)

### Community 26 - "GoogleTokenVerifierClient"
Cohesion: 0.22
Nodes (3): GoogleTokenVerifierClient, ParameterizedTypeReference<Map<String, Object>>, GoogleTokenVerifierClientTest

### Community 28 - "MembershipInvitation"
Cohesion: 0.08
Nodes (5): MembershipInvitation, MembershipInvitationJpaEntity, MembershipInvitationJpaRepository, MembershipInvitationRepositoryAdapter, MembershipInvitationTest

### Community 29 - "TenantJpaEntity"
Cohesion: 0.13
Nodes (3): TenantJpaEntity, TenantJpaRepository, TenantRepositoryAdapter

### Community 31 - "AuditLog"
Cohesion: 0.09
Nodes (12): AuditLogRepository, AuditLog, AuditLogJpaRepository, AuditLogRepositoryAdapter, ProjectStatus, ACTIVE, ProjectType, COMMERCIAL (+4 more)

### Community 32 - "BudgetRange"
Cohesion: 0.14
Nodes (11): BudgetRange, FROM_100M_TO_250M, FROM_250M_TO_500M, FROM_50M_TO_100M, OVER_500M, UNDER_50M, LotOwnership, IN_PURCHASE (+3 more)

### Community 34 - "MembershipJpaEntity"
Cohesion: 0.08
Nodes (6): MembershipStatus, ACTIVE, INVITED, MembershipJpaEntity, MembershipJpaRepository, MembershipRepositoryAdapter

### Community 35 - "V2__create_event_publication.sql"
Cohesion: 0.83
Nodes (3): event_publication, idx_event_publication_completion_date, idx_event_publication_publication_date

### Community 38 - "Role"
Cohesion: 0.12
Nodes (5): Role, ADMIN, MEMBER, WORKER, ActiveUserProjection

### Community 40 - "MembershipRepository"
Cohesion: 0.12
Nodes (18): AcceptInvitationUseCase, GoogleAuthUseCase, InvitationGate, InvitationQueryService, InviteMembershipUseCase, LoginUseCase, EmailSender, MembershipInvitationRepository (+10 more)

### Community 43 - "package.json"
Cohesion: 0.29
Nodes (5): dependencies, @neon/config, @neon/env, @neon/config, @neon/env

### Community 45 - "Backend Guidelines (`saas-backend`)"
Cohesion: 0.50
Nodes (3): 1. Patrón Arquitectónico y Estructura, 2. Reglas Innegociables del Backend, Backend Guidelines (`saas-backend`)

### Community 46 - "DocumentService"
Cohesion: 0.14
Nodes (6): DocumentService, TransactionSynchronization, StoredBinary, FileUpload, UploadDocumentCommand, DocumentVersion

### Community 47 - "ProjectServiceTest.java"
Cohesion: 0.14
Nodes (8): TenantQueryService, ProjectAssignmentRepository, ProjectPhoto, ProjectAreaRepository, ProjectPhotoRepository, ProjectRepository, ProjectStageRepository, ProjectServiceTest

### Community 48 - "ExternalIdentity"
Cohesion: 0.12
Nodes (5): ExternalIdentityRepository, ExternalIdentity, ExternalIdentityJpaEntity, ExternalIdentityJpaRepository, ExternalIdentityRepositoryAdapter

### Community 49 - "V13__create_workers.sql"
Cohesion: 0.83
Nodes (3): idx_workers_project, idx_workers_tenant, workers

### Community 51 - "ProjectStageService.java"
Cohesion: 0.13
Nodes (9): AuditEventListener, MembershipRevocationListener, DocumentVersionUploaded, MembershipRevoked, ProjectAssignmentChanged, ProjectChanged, ProjectCreated, ProjectStageClosed (+1 more)

### Community 54 - ".from"
Cohesion: 0.11
Nodes (5): Task, AreaResponse, AssignedUser, StatusResponse, TaskResponse

### Community 55 - "AuthController.java"
Cohesion: 0.10
Nodes (16): AcceptInvitationCommand, GoogleAuthCommand, LoginCommand, RegisterTenantCommand, AuthController, AcceptInvitationRequest, ForgotPasswordRequest, GoogleAuthRequest (+8 more)

### Community 57 - "org.hibernate.annotations.Filter"
Cohesion: 0.16
Nodes (5): DocumentEntity, DocumentVersionChangeEntity, ProjectPhotoEntity, SiteLogEntryEntity, SiteLogRecordEntity

### Community 60 - "NeonJdbcConfig.java"
Cohesion: 0.18
Nodes (4): NeonConnectionDetails, NeonFlywayConnectionDetails, NeonJdbcConfig, PostgresUrl

### Community 63 - "Document"
Cohesion: 0.16
Nodes (7): AssetKind, DOCUMENT, IMAGE, RENDER_3D, Document, DocumentResponse, UploadDocumentRequest

### Community 64 - "TaskAreaDetails"
Cohesion: 0.05
Nodes (37): CapituloPresupuestal, ACABADOS, CIMENTACION, ESTRUCTURA, INSTALACIONES, MAMPOSTERIA, OTRO, CategoriaInsumo (+29 more)

### Community 65 - "S3ObjectStorageAdapterTest.java"
Cohesion: 0.06
Nodes (4): S3ObjectStorageAdapter, StorageConfig, S3ObjectStorageAdapterTest, JwtServiceTest

### Community 66 - "PersonnelServiceTest.java"
Cohesion: 0.42
Nodes (7): PersonnelPermissionService, InviteWorkerUseCase, PersonnelService, WorkerPositionService, WorkerPositionRepository, WorkerRepository, ProjectTenantPort

### Community 67 - "ProjectAssignmentRepositoryAdapter"
Cohesion: 0.10
Nodes (3): ProjectAssignment, ProjectAssignmentJpaRepository, ProjectAssignmentRepositoryAdapter

### Community 71 - "ObjectStoragePort"
Cohesion: 0.13
Nodes (4): ObjectStoragePort, FakeStorageConfig, ObjectStoragePort, SiteLogIntegrationTest

### Community 72 - "ProjectRole"
Cohesion: 0.11
Nodes (8): ProjectAssignmentService, ProjectRole, LEAD, MEMBER, AssignProjectRequest, ProjectAssignmentController, ProjectAssignmentResponse, UpdateProjectAssignmentRequest

### Community 73 - "org.springframework.web.bind.annotation.GetMapping"
Cohesion: 0.17
Nodes (5): AddVersionRequest, DocumentController, DocumentVersionResponse, ProjectPhotoController, ProjectPhotoResponse

### Community 76 - "DocumentRepositoryAdapter"
Cohesion: 0.11
Nodes (5): DocumentJpaRepository, DocumentRepositoryAdapter, DocumentVersionChangeJpaRepository, DocumentVersionEntity, DocumentVersionJpaRepository

### Community 77 - "projects"
Cohesion: 0.05
Nodes (51): idx_project_assignments_project_role, idx_projects_tenant, projects, idx_tasks_project, idx_tasks_tenant, idx_tasks_tenant_project, tasks, idx_project_areas_project (+43 more)

### Community 78 - "DocumentServiceTest"
Cohesion: 0.17
Nodes (3): AddVersionCommand, DownloadLink, DocumentServiceTest

### Community 79 - "AuthenticatedUser"
Cohesion: 0.19
Nodes (6): UserResponse, UserController, PersonnelController, WorkerPositionResponse, WorkerResponse, AuthenticatedUser

### Community 81 - "AreaDetailsRequest"
Cohesion: 0.27
Nodes (4): TaskAreaDetailsValidator, AreaDetailsRequest, CreateTaskRequest, TaskAreaDetailsValidatorTest

### Community 82 - "TaskService"
Cohesion: 0.13
Nodes (10): TaskCreationPermissionService, TaskService, TaskStatusService, TaskRepository, TaskStatusRepository, CreateTaskStatusRequest, TaskStatusController, TaskStatusResponse (+2 more)

### Community 84 - "RealtimeSubscriptionRegistry"
Cohesion: 0.13
Nodes (4): ProjectChangeEventRelay, RealtimeSubscriptionRegistry, Subscription, RealtimeSubscriptionRegistryTest

### Community 86 - "TaskServiceTest.java"
Cohesion: 0.12
Nodes (9): AreaTipo, COMPRAS_ALMACEN, CONTABILIDAD_FINANZAS, DISENO_ARQUITECTURA, LEGAL_TRAMITES, OBRA_INGENIERIA, PERSONALIZADA, CreateProjectAreaRequest (+1 more)

### Community 88 - "SiteLogEntry"
Cohesion: 0.17
Nodes (5): DocumentTenantPort, SiteLogRepository, SiteLogService, SiteLogEntry, SiteLogServiceTest

### Community 89 - "org.springframework.context.annotation.Configuration"
Cohesion: 0.16
Nodes (3): JwtConfig, WebConfig, OpenEntityManagerInViewFilter

### Community 94 - "ProjectStageService"
Cohesion: 0.12
Nodes (3): ProjectStageService, ProjectStageController, ProjectStageResponse

### Community 96 - "StageColor"
Cohesion: 0.15
Nodes (11): StageColor, ACCENT, LAVENDER, SAGE, SAND, TOSCA, CreateProjectStageRequest, Stage (+3 more)

### Community 98 - "org.springframework.web.bind.annotation.RequestMapping"
Cohesion: 0.12
Nodes (13): AuditQueryService, AuditController, AuditEventResponse, AccountController, AccountProfileResponse, CompanyResponse, UpdateAccountProfileRequest, UpdateCompanyRequest (+5 more)

### Community 109 - "V23__create_audit_log.sql"
Cohesion: 0.60
Nodes (5): audit_log, idx_audit_log_tenant_actor_occurred, idx_audit_log_tenant_entity_occurred, idx_audit_log_tenant_occurred, idx_audit_log_tenant_type_occurred

### Community 110 - "Despliegue"
Cohesion: 0.18
Nodes (7): Despliegue, Destino de despliegue (pendiente), Imagen Docker, Integración continua, Secrets requeridos en GitHub, Verificación post-despliegue, ConstructoraApplication

### Community 121 - "ProjectProgressService"
Cohesion: 0.40
Nodes (4): ProjectProgressService, ProjectProgressController, ProjectProgressResponse, UpdateProjectProgressRequest

### Community 124 - "Guía de desarrollo"
Cohesion: 0.25
Nodes (8): Base de datos, Configuración local, Convenciones de desarrollo, Correo: verificación y solución de problemas, Ejecutar la aplicación, Guía de desarrollo, Pruebas, Requisitos previos

### Community 127 - "V29__create_site_log.sql"
Cohesion: 0.60
Nodes (5): idx_site_log_project, idx_site_log_stage, idx_site_log_tenant, idx_site_log_tenant_project_stage, site_log_entries

### Community 131 - "V31__create_site_log_records.sql"
Cohesion: 0.83
Nodes (3): idx_sitelog_records_project_event, idx_sitelog_records_tenant_project, site_log_records

## Knowledge Gaps
- **76 isolated node(s):** `@neon/env`, `com.SaaS:Constructora`, `IMAGE`, `DOCUMENT`, `RENDER_3D` (+71 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 333 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **78 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Role` connect `Role` to `Worker`, `Membership`, `.list`, `TaskStatus`, `ProjectStage`, `UserSummary`, `AuthControllerTest.java`, `list`, `ProjectArea`, `ProjectAssignmentDelegationTest`, `User`, `ProjectServiceTest`, `AuditLog`, `MembershipJpaEntity`, `Membership`, `MembershipRepository`, `.create`, `uuid`, `DocumentService`, `ProjectServiceTest.java`, `httpstatus`, `ProjectStageService.java`, `.from`, `ProjectService`, `.create`, `DocumentServiceTest`, `AuthenticatedUser`, `.verify`, `TaskService`, `TaskServiceTest.java`, `SiteLogEntry`, `ProjectStageService`, `StageColor`, `.findActiveByUserIdAndTenantId`, `.listaLasTareasConEstadoAreaYUsuariosResueltos`, `DocumentService.java`, `.getBoard`, `ProjectProgressService`, `org.springframework.security.oauth2.jwt.Jwt`?**
  _High betweenness centrality (0.100) - this node is a cross-community bridge._
- **What connects `@neon/env`, `com.SaaS:Constructora`, `IMAGE` to the rest of the system?**
  _76 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `Worker` be split into smaller, more focused modules?**
  _Cohesion score 0.08677098150782361 - nodes in this community are weakly interconnected._
- **Why does `AuthenticatedUser` connect `AuthenticatedUser` to `.associate`, `TaskStatus`, `ProjectArea`, `ProjectServiceTest`, `SiteLogRecordService`, `MembershipValidationFilter.java`, `AuditLog`, `Role`, `httpstatus`, `.unassign`, `ProjectRole`, `org.springframework.web.bind.annotation.GetMapping`, `.create`, `TaskService`, `ProjectController.java`, `ProjectStageService`, `org.springframework.web.bind.annotation.RequestMapping`, `.listaLasTareasConEstadoAreaYUsuariosResueltos`, `CurrentUserArgumentResolver.java`, `ProjectProgressService`, `org.springframework.security.oauth2.jwt.Jwt`?**
  _High betweenness centrality (0.044) - this node is a cross-community bridge._
- **Should `Membership` be split into smaller, more focused modules?**
  _Cohesion score 0.07355769230769231 - nodes in this community are weakly interconnected._
- **Why does `Membership` connect `Membership` to `MembershipJpaEntity`, `UserSummary`, `.findActiveByUserIdAndTenantId`, `Membership`, `MembershipRepository`, `list`, `Role`, `AuthControllerTest.java`, `httpstatus`, `User`, `JwtService.java`, `AuthController.java`, `.updateProfile`, `MembershipValidationFilter.java`?**
  _High betweenness centrality (0.041) - this node is a cross-community bridge._
- **Should `TaskStatus` be split into smaller, more focused modules?**
  _Cohesion score 0.11083743842364532 - nodes in this community are weakly interconnected._