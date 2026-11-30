# Deployment auf Hostinger VPS (Terraform + Nginx + GitHub Actions)

Die komplette Infrastruktur (**Docker**, **PostgreSQL 16**, **Ktor-Backend** und **Nginx Reverse Proxy** inkl. Compose-WasmJS-Web-App) wird deklarativ über **Terraform** (`infra/terraform/`) verwaltet und automatisch über `.github/workflows/ci-cd.yml` deployed.

## Erforderliche GitHub-Parameter (Minimal-Setup)

In GitHub unter **Settings → Secrets and variables → Actions → Secrets** müssen nur **2 Secrets** eingetragen werden:

| Secret | Pflicht | Beschreibung |
| --- | :---: | --- |
| `VPS_HOST` | Ja | Öffentliche IP-Adresse oder Hostname des Hostinger VPS (z. B. `123.45.67.89`) |
| `VPS_SSH_KEY` | Ja | Privater SSH-Key für den Login auf den Hostinger VPS (Public Key liegt auf dem VPS in `~/.ssh/authorized_keys`) |

> **Keine manuellen Passwörter nötig:** `POSTGRES_PASSWORD` und `JWT_SECRET` werden beim ersten Lauf automatisch von Terraform (`random_password`) erzeugt und sicher im Terraform-State (`/opt/gymloop/terraform/terraform.tfstate`, `chmod 600`) auf dem VPS gespeichert.

### Optionale GitHub Variables (**Settings → Secrets and variables → Actions → Variables**)

| Variable | Standard | Beschreibung |
| --- | --- | --- |
| `VPS_USER` | `root` | SSH-Benutzer auf dem Hostinger VPS |
| `VPS_PORT` | `22` | SSH-Port des VPS |
| `DOMAIN_NAME` | `_` | Eigene Domain für Nginx `server_name` (Standard `_` funktioniert direkt über die VPS-IP) |
| `APP_PATH` | `/` | URL-Pfad für die Web-App über Nginx (z. B. `/` oder `/gymloop`) |

## Ablauf der CI/CD-Pipeline

1. **Check & Vorkompilierung (`verify-and-build`)** – läuft bei jedem Push und Pull Request:
   - Startet PostgreSQL 16 als Service-Container und führt `:core:jvmTest`, `:server:test` und `:app:shared:testAndroidHostTest` aus.
   - Kompiliert **Android Debug APK**, **Ktor Server (`installDist`)** und **Compose Web-App (`wasmJsBrowserDistribution`)** vollständig vor.
   - Prüft die Terraform-Konfiguration (`terraform fmt -check`, `terraform validate`).
   - Packt `server-dist.tar.gz` und `webapp-dist.tar.gz` als Build-Artefakte (auf dem VPS läuft kein Gradle-Build!).
2. **Automatisches Deployment (`deploy-vps`)** – läuft bei Push auf `main` oder manuell via *Run workflow*:
   - Bootstrappt den Hostinger VPS idempotent über Terraform (Docker-Installation falls fehlend, UFW-Ports `22`/`80`/`443`, Verzeichnisse unter `/opt/gymloop`).
   - Lädt die vorkompilierten Server- und Web-Bundles sowie die gerenderte Nginx-Konfiguration hoch.
   - Startet/aktualisiert über den Terraform Docker-Provider (via SSH) `gymloop-postgres`, `gymloop-server` und `gymloop-nginx` im isolierten Netzwerk `gymloop-net`.
   - Öffnet über **Nginx (Port 80)** die Web-App unter `APP_PATH` (inkl. SPA-Fallback & Wasm-Komprimierung), `/api/` → `gymloop-server:8080/api/` und `/health` → `gymloop-server:8080/health`.
   - Führt abschließend einen Live-Smoke-Test gegen Nginx durch.
