# gymloop

Fitness-App auf Basis von **Kotlin Multiplatform (KMP)** und **Compose Multiplatform** (Android, iOS, Web) mit einem **Ktor-Server** und **PostgreSQL**-Persistenz.

## App-Vorschau (Screenshots)

### Desktop / Web (Adaptive Ansicht)

#### 1. Anmeldung & Registrierung (JWT-Authentifizierung)
![Desktop – Anmeldung & Registrierung](./docs/screenshots/01-desktop-auth-login.png)

#### 2. Übungen, Persönliche Rekorde & Volumen-Verlauf (Two-Pane)
![Desktop – Übungen & Verlauf (Trend: Besser)](./docs/screenshots/02-desktop-exercises-better.png)

#### 3. Persönlichen Rekord erfassen (Dialog)
![Desktop – Rekord erfassen](./docs/screenshots/03-desktop-add-record-dialog.png)

#### 4. Protein-Tracking & Tagesfortschritt (81 % des Tagesziels)
![Desktop – Protein-Tracking (Fortschritt)](./docs/screenshots/04-desktop-protein-progress.png)

#### 5. Tägliches Proteinziel eintragen / anpassen & Ziel erreicht (100 %)
![Desktop – Proteinziel-Editor & Ziel erreicht](./docs/screenshots/05-desktop-protein-goal-editor.png)

### Smartphone / Kompakte Ansicht

| JWT-Anmeldung | Übungsliste & Trends |
| :---: | :---: |
| <img src="./docs/screenshots/06-mobile-auth.png" alt="Mobile – Anmeldung" width="300" /> | <img src="./docs/screenshots/07-mobile-exercises-list.png" alt="Mobile – Übungsliste" width="300" /> |

| Übungs-Detail & Verlaufsgraph | Protein-Tracking & Tagesziel |
| :---: | :---: |
| <img src="./docs/screenshots/08-mobile-exercises-detail.png" alt="Mobile – Übungsdetail & Verlauf" width="300" /> | <img src="./docs/screenshots/09-mobile-protein-tracker.png" alt="Mobile – Protein-Tracking (Ziel erreicht)" width="300" /> |

### iOS (Liquid Glass Design)

| iOS – JWT-Anmeldung | iOS – Übungsliste & Trends |
| :---: | :---: |
| <img src="./docs/screenshots/10-ios-liquid-glass-auth.png" alt="iOS Liquid Glass – Anmeldung" width="300" /> | <img src="./docs/screenshots/11-ios-liquid-glass-exercises-list.png" alt="iOS Liquid Glass – Übungsliste" width="300" /> |

| iOS – Übungs-Detail & Verlaufsgraph | iOS – Protein-Tracking & Tagesziel |
| :---: | :---: |
| <img src="./docs/screenshots/12-ios-liquid-glass-exercises-detail.png" alt="iOS Liquid Glass – Übungsdetail & Verlauf" width="300" /> | <img src="./docs/screenshots/13-ios-liquid-glass-protein-tracker.png" alt="iOS Liquid Glass – Protein-Tracking" width="300" /> |

---

This is a Kotlin Multiplatform project targeting Android, iOS, Web, Server.

* [/app/iosApp](./app/iosApp/iosApp) contains an iOS application. Even if you’re sharing your UI with Compose
  Multiplatform,
  you need this entry point for your iOS app. This is also where you should add SwiftUI code for your project.

* [/app/shared](./app/shared/src) is for code that will be shared across your Compose Multiplatform applications.
  It contains several subfolders:
    - [commonMain](./app/shared/src/commonMain/kotlin) is for code that’s common for all targets.
    - Other folders are for Kotlin code that will be compiled for only the platform indicated in the folder name.
      For example, if you want to use Apple’s CoreCrypto for the iOS part of your Kotlin app,
      the [iosMain](./app/shared/src/iosMain/kotlin) folder would be the right place for such calls.
      Similarly, if you want to edit the Desktop (JVM) specific part, the [jvmMain](./app/shared/src/jvmMain/kotlin)
      folder is the appropriate location.

* [/core](./core/src) is for the code that will be shared between all targets in the project.
  The most important subfolder is [commonMain](./core/src/commonMain/kotlin). If preferred, you
  can add code to the platform-specific folders here too.

* [/server](./server/src/main/kotlin) is for the Ktor server application.

### Running the apps

Use the run configurations provided by the run widget in your IDE's toolbar. You can also use these commands and
options:

- Android app: `./gradlew :app:androidApp:assembleDebug`
- Server: `./gradlew :server:run`
- Web app:
    - Wasm target (faster, modern browsers): `./gradlew :app:webApp:wasmJsBrowserDevelopmentRun`
    - JS target (slower, supports older browsers): `./gradlew :app:webApp:jsBrowserDevelopmentRun`
- iOS app: open the [/app/iosApp](./app/iosApp) directory in Xcode and run it from there.

### Running tests

Use the run button in your IDE's editor gutter, or run tests using Gradle tasks:

- Android tests: `./gradlew :app:shared:testAndroidHostTest`
- Server tests: `./gradlew :server:test`
- Web tests:
    - Wasm target: `./gradlew :app:shared:wasmJsTest`
    - JS target: `./gradlew :app:shared:jsTest`
- iOS tests: `./gradlew :app:shared:iosSimulatorArm64Test`

---

Learn more about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html),
[Compose Multiplatform](https://kotlinlang.org/compose-multiplatform/),
[Kotlin/Wasm](https://kotl.in/wasm/)…

We would appreciate your feedback on Compose/Web and Kotlin/Wasm in the public Slack
channel [#compose-web](https://slack-chats.kotlinlang.org/c/compose-web).
If you face any issues, please report them on [YouTrack](https://youtrack.jetbrains.com/newIssue?project=CMP).