# Module 3 Work Order and Mechanic Workflow

This branch integrates Dong Mingkang's local Module 3 extension into the team's Spring Boot and OSGi applications. The upstream domain remains based on [carservice-api](https://github.com/umilutinovic25-hash/carservice-api). The shared `autocare.workflow.Workflow` source lives in `shared/workflow-core` and is compiled by both builds using Maven build-helper. No separately installed local JAR is required.

The four additions are quotation approval, automatic mechanic allocation, recorded work sessions, and independent quality control. The flow is `RECEIVED → AWAITING_APPROVAL → IN_PROGRESS → QUALITY_CHECK → COMPLETED`, with rejection/revision, failed-QC rework, and guarded cancellation. A quoted scope cannot be edited, a changed quote clears consent, active clocks block QC/cancellation, and direct completion cannot bypass inspection.

## Spring Boot

From `spring-boot-app`, run `bash mvnw spring-boot:run`. The existing shared page layout, Module 1 form login and email accounts are retained. Staff use `/work-orders`; customers use `/my/work-orders`. The existing advisor and Ahmad customer demo accounts are unchanged.

On the H2 demonstration profile, `Module3DemoData` links `tech1@example.com` and `tech2@example.com` (demo password `mechanic123`) to GENERAL mechanics. The second identity has inspection duty. These are staff accounts using the existing `SERVICE_ADVISOR` role. `MechanicIdentity` stores duty mappings; it is not a second login system or a new global role. An admin can map existing staff accounts to mechanics from the work-order list page. Demonstration credentials are not a production account-provisioning mechanism.

`WorkflowActors` resolves customer ownership and mechanic duties from the authenticated email. Clients cannot assume a different mechanic by changing request IDs. `WorkOrderApiSecurity` protects Module 3's API with login and CSRF; it does not open or relax another module's API. The remaining team's API policy is unchanged.

The REST actions are `quotation`, `approval`, `auto-assign`, `clock-in`, `clock-out`, `submit-quality` and `quality-check` below `/api/work-orders/{id}`. Existing order CRUD, items and status endpoints remain, with the new domain guards. Quality submission through the generic status endpoint also verifies the assigned mechanic.

`V7__module3_workflow.sql` adds workflow JSON/version columns and the duty table without inferring historical approvals or time. Existing V3 belongs to appointments and is preserved. The team's default H2 profile is in memory and resets on restart; the HTTP smoke script deliberately overrides it with a disposable file database to verify persisted workflow state. V7 is tested independently in H2 MySQL mode. A full production MySQL/Flyway rollout is not established by this change; the existing V3 migration references plural table names whereas V1 creates singular names, an upstream issue not rewritten here.

## OSGi

From `osgi-app`, run `bash mvnw verify`, then `java -jar autocare-app/target/autocare.jar`.

`autocare-workorder` follows the existing bnd 7.1.0 and Declarative Services model. `WorkOrderServiceImpl` provides the exported `WorkOrderService` API and Module 1's `WorkOrderLookup`. `WorkOrderCommands` is an immediate DS component so its single local Gogo session survives separate commands. It uses Module 1's `AccountService`; the shell's one-user-at-a-time model follows the existing customer command adapter.

Example, using the team's VKA8821 vehicle:

```text
workorder:login advisor@example.com advisor123
workorder:create VKA8821 "Oil service"
workorder:quote 1001 "Inspect oil condition" 150.00 GENERAL
workorder:login ahmad@example.com customer123
workorder:approve 1001
workorder:login advisor@example.com advisor123
workorder:assign 1001
workorder:start 1001
workorder:login tech1@example.com mechanic123
workorder:clockin 1001
workorder:clockout 1001
workorder:submit 1001
workorder:login tech2@example.com mechanic123
workorder:pass 1001 "Road test passed"
```

Commands also include `list`, `show`, `reject`, `fail`, `cancel` and `logout`. `fail` returns work for repair; the mechanic resubmits it before a later pass. IDs are generated in the running bundle, so use the returned ID if it differs from this fresh-run example.

`AppointmentWorkOrderBridge` implements Module 2's new `WorkOrderCreation` callback. Appointment conversion now creates a real Module 3 order, rather than incrementing a placeholder sequence. The callback is optional/dynamic: when Module 3 is unavailable, conversion is refused and the appointment remains unconverted. Module 1 consumes the registered `WorkOrderLookup` for open-order checks and service history.

OSGi demonstration orders live in memory. Stopping/restarting Module 3 removes/re-registers its services and resets its order state. This is deliberately not durable storage. The Spring implementation continues to provide the team's existing work-order interfaces to inventory and billing; its paid-invoice regression passes. The unfinished OSGi billing scaffold is not claimed as a complete payment integration.

## Verification

Verified on macOS ARM64 with Oracle JDK 17.0.11 on 26 December 2026:

- Spring `bash mvnw -B verify`: 204 tests, zero failures/errors/skips. This includes the shared core's 8 tests, 39 tests in the Module 3 workflow/regression suites, and other team regression suites; the 8 core tests are included in the 39 and 204 totals.
- OSGi `bash mvnw -B verify`: 44 tests across the reactor, including 6 Module 3 service/integration tests; zero failures/errors/skips.
- `python3 verification/module3_spring_http.py`: real team form logins, CSRF-protected API actions, owner/staff pages and completed state after a JVM restart using disposable file H2.
- `python3 verification/module3_osgi_runtime.py`: the actual packaged Felix/Gogo application, clock/QC guards, owner approval, rework, Module 1 lookup, Module 2 real-order conversion, and stop/start callback rebinding. The script uses a Unix PTY.

Both verification scripts start and stop their own processes. Port 18081 must be free for the Spring script. Set `JAVA_HOME` to the JDK to use. No tests establish production load behaviour or formal user acceptance.

The four PNG diagrams and editable draw.io files in `docs/diagrams` describe this integrated branch. They replace the earlier standalone HTTP/ServiceTracker architecture.
