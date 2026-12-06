# kotlin-on-backend

Slides for a 20 minute talk on Kotlin + Spring Boot, built with [reveal.js](https://revealjs.com).
No npm or build step: reveal.js 6.0.2 is vendored in `vendor/` (copied from the GitHub release tarball,
sha256 `441971008b214586af6feeb4d1125ece8f9f9a3803bad9069cdbfa0498576ccf`).

Open `slides.html` in a browser.

| Key | Action |
|---|---|
| `S` | Speaker view (notes, timer, next slide) |
| `F` | Fullscreen |
| `Esc` / `O` | Slide overview |

PDF export: open `slides.html?print-pdf` in Chrome and print to PDF.

Slides are Markdown inside `<script type="text/template">` blocks; slides are separated by `---`,
speaker notes start with `Note:`.

## Try it live

The code from the slides is a runnable Spring Boot 4.2 / Kotlin 2.4 app in `src/`.
You need JDK 25 and Docker or Podman (for Testcontainers); nothing else.

```bash
./gradlew test          # web slices with MockK, plus an e2e test: HTTP → controller → JPA → PostgreSQL
./gradlew bootTestRun   # the app on :8080, PostgreSQL in a container
```

```bash
curl -X POST localhost:8080/customers -H 'Content-Type: application/json' -d '{"name":"Ada"}'
curl -X POST localhost:8080/customers/1/orders -H 'Content-Type: application/json' -d '{"item":"Keyboard","amount":49.90}'
curl localhost:8080/customers/1/overview
curl -X POST localhost:8080/payments -H 'Content-Type: application/json' -d '{"customer":"c-7","amount":5000}'   # 402
```

| Slide | Code |
|---|---|
| Kotlin next to Java | `build.gradle.kts` |
| Tests: low risk, high learning | `CustomerE2ETest`, `E2ETest` |
| Data classes, extensions | `customer/CustomerDto.kt` |
| Read-only in the type | `overview/ImmutabilityTest` |
| Type-safe configuration, value classes | `payment/Payments.kt` |
| Null safety, checked exceptions | `customer/CustomerController.kt` |
| Sealed results | `payment/PaymentController.kt` |
| More DSLs: routes, beans, tests | `AppConfig.kt`, `CustomerControllerTest`, `PaymentControllerTest` |
| Coroutines | `overview/OverviewController.kt` |

The missing `api-key` failing at startup: `./gradlew bootTestRun --args='--spring.profiles.active=prod'`.
The Spring Security DSL slide is not part of the app: it needs an OAuth2 issuer.

## Credits

The favicon and the title slide image are Kodee, the Kotlin mascot, from the official
[Kotlin brand assets](https://kotlinlang.org/docs/kotlin-brand-assets.html#kotlin-mascot)
("petite" and "waving" variants, unmodified), used under the
[Kotlin mascot guidelines](https://resources.jetbrains.com/storage/products/kotlin/docs/Kotlin_Mascot_Guidelines.pdf).
