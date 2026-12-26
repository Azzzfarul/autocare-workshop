# AutoCare Workshop

A car service workshop management system for **WIF3006 Component-Based Software Engineering (Group 10)**.
The same system is built twice, with two component models:

- **Spring Boot** (`spring-boot-app/`): the full web app with a database and web pages.
- **OSGi** (`osgi-app/`): each module is an OSGi bundle, run on Apache Felix and used from the Gogo shell.

Built on [carservice-api](https://github.com/umilutinovic25-hash/carservice-api) by Uroš Milutinović.
The original README is kept in [`spring-boot-app/README-base-app.md`](spring-boot-app/README-base-app.md).

## Project structure

```
autocare-workshop/
├── spring-boot-app/          Spring Boot version (web UI + REST API + database)
│   └── src/main/java/rs/milutinovic/carservice/
│       ├── customer/, vehicle/       Module 1
│       ├── account/                  Module 1 (new): login and roles
│       ├── appointment/              Module 2 (new)
│       ├── workorder/, mechanic/     Module 3
│       ├── inventory/                Module 4 (new)
│       ├── invoice/                  Module 5
│       ├── servicecatalog/           existing, shared (used by Modules 2 and 3)
│       └── web/                      home page
└── osgi-app/                 OSGi version
    ├── autocare-common/              shared API (ModuleInfo) + autocare:modules command
    ├── autocare-customer/            Module 1 bundle
    ├── autocare-appointment/         Module 2 bundle
    ├── autocare-workorder/           Module 3 bundle
    ├── autocare-inventory/           Module 4 bundle
    ├── autocare-billing/             Module 5 bundle
    └── autocare-app/                 packs everything into one runnable jar
```

## Who owns what

| Module | Owner | Spring Boot packages | Web page | OSGi bundle |
|---|---|---|---|---|
| 1. Customer & Vehicle Management | Azfarul | `customer`, `vehicle`, `account` | `/customers` | `autocare-customer` |
| 2. Appointment Booking & Scheduling | Insyirah | `appointment` | `/appointments` | `autocare-appointment` |
| 3. Work Order & Mechanic Workflow | Dong Mingkang | `workorder`, `mechanic` | `/work-orders` | `autocare-workorder` |
| 4. Parts Inventory & Procurement | Yong Yew Sing | `inventory` | `/inventory` | `autocare-inventory` |
| 5. Billing, Payment & Reports | Neha | `invoice` | `/billing` | `autocare-billing` |

Module 3 is implemented on this branch. See [the Module 3 implementation and verification guide](docs/MODULE3.md) for work-order pages, customer approval, mechanic duties and OSGi commands. Other module pages follow their owners’ implementation status.

## What you need

- **JDK 17 or newer** (check with `java -version`)
- Nothing else: Maven comes with the project (`mvnw` / `mvnw.cmd`)

On Windows use `mvnw.cmd`. On Mac or Linux use `./mvnw`.

## Run the Spring Boot app

```
cd spring-boot-app
mvnw.cmd spring-boot:run
```

Then open:

- Web app: http://localhost:8080
- API docs (Swagger): http://localhost:8080/swagger-ui.html
- Database console: http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:carservice`, user `sa`, no password)

The database is in memory, so data resets every time the app restarts.

Run the tests with `mvnw.cmd test`.

### Demo logins

| Role | Email | Password | Can open |
|---|---|---|---|
| Admin | `admin@example.com` | `admin123` | All staff pages and `/admin` |
| Service advisor | `advisor@example.com` | `advisor123` | All staff pages |
| Customer | `ahmad@example.com` | `customer123` | Only the customer portal, `/my` |

Customers can also create their own login at `/register`. Staff logins are created by an admin at `/admin/accounts`.

The REST API, Swagger and the database console need no login, so they are easy to test and demo.
The access rules are in `config/SecurityConfig.java`. Any page not listed there is staff-only.

## Run the OSGi app

```
cd osgi-app
mvnw.cmd package
java -jar autocare-app/target/autocare.jar
```

You get a `g!` prompt (the Gogo shell). Useful commands:

| Command | What it does |
|---|---|
| `autocare:modules` | List the AutoCare modules that are running |
| `lb` | List all bundles with their IDs |
| `stop <id>` / `start <id>` | Stop or start a bundle (try it on a module, then run `autocare:modules` again) |
| `scr:list` | List Declarative Services components |
| `customer:login advisor@example.com advisor123` | Log in to Module 1. The demo logins are the same as in the web app |
| `customer:list`, `customer:alerts`, `customer:show VKA8821` | Try Module 1. All its commands are listed at the top of `CustomerCommands.java` |

| `appointment:bays`, `appointment:list`, `appointment:avail <date> <slot>` | Try Module 2: list bays, list appointments, or check availability (`09:00`, `11:00`, `14:00`, `16:00`) |
| `appointment:book <plate> "<service>" <bayId> "<mechanic>" <date> <slot>` | Book an appointment (checks customer and plate via Module 1) |
| `appointment:reschedule <id> <date> <slot> <bayId>` / `appointment:cancel <id>` | Reschedule or cancel a `CONFIRMED` appointment (at least 24 hours before) |
| `appointment:walkin "<name>" <phone> <plate> "<service>"`, `appointment:walkins`, `appointment:walkinStatus <id> <status>` | Manage the walk-in queue (`WAITING`, `IN_SERVICE`, `DONE`) |
| `appointment:convert <id>`, `appointment:reminders`, `appointment:remind <id>` | Convert an appointment to a work order or manage 48-hour reminders |

Press `Ctrl+C` to quit.

## Rules for working together

1. **Only change files in your own module** (your packages, your templates folder, your bundle).
2. **Shared files belong to Azfarul**: `pom.xml` files, `templates/fragments/layout.html`, `web/HomeController.java`, `autocare.bndrun`, this README. Ask before changing them.
3. **Keep base-app code as it is** unless your module modifies it on purpose (for example Module 3's status flow or Module 5's invoices). Mark what you changed, because the report has to show existing vs new work.
4. **Web pages**: use the shared layout (copy `coming-soon.html` as a starting point) and put your templates in `src/main/resources/templates/<your-package>/`.
   - Write forms with `th:action="@{...}"`, not plain `action`. Otherwise the form has no CSRF token and submitting it gives "Access denied".
   - To run an action from a form, use `PageActions` in `common/web`. It turns a business error into a message on the page. See `VehiclePageController`.
   - In tests, add `@WithMockUser(roles = "ADMIN")` to open a page, and `.with(csrf())` to every web form POST. `/api` calls need neither. See `InventoryFlowIntegrationTest`.
   - Don't show module numbers ("Module 3"), the course code, the group number or member names on a page. The site should look like a real product, and `WebPagesTest.pagesShowNoAssignmentWording` fails if it finds wording like this.
5. **OSGi bundles**: public interfaces and models go in an exported `api` package; implementations go in `internal`. Store data in memory (for example a `ConcurrentHashMap`). To use another module, depend on its `api` package and get its service with `@Reference`.
6. **Database migrations** (`db/migration`, used by MySQL): V5 and V6 belong to Module 1. Use V7 or later, and agree on the number in the group first.

## Git workflow

1. Pull the latest `main` before you start: `git pull origin main`
2. Work on your own branch, for example `module-2-appointment`
3. Commit often with clear messages, for example `Module 2: add reschedule appointment`
4. Push your branch and open a pull request into `main`. Azfarul reviews and merges.
5. Make sure `mvnw.cmd test` passes before opening a pull request.

## Module 3 integrated branch

The `module-3-workflow` branch includes the shared workflow rules, Spring account/duty integration, Declarative Services/Gogo implementation, and reproducible runtime checks. See [docs/MODULE3.md](docs/MODULE3.md), [editable diagrams](docs/diagrams), and the [synchronised report snapshot](docs/report/AutoCare-Report-Integrated.pdf). The report snapshot preserves other members’ content as exported; it is not a certification of the whole group submission.
