locals {
  normalized_path = var.app_base_path == "/" ? "/" : "/${trim(var.app_base_path, "/")}"
  server_hash     = fileexists(var.server_artifact_path) ? filesha256(var.server_artifact_path) : "missing"
  webapp_hash     = fileexists(var.webapp_artifact_path) ? filesha256(var.webapp_artifact_path) : "missing"
  dockerfile_path = "${path.module}/../../server/Dockerfile.runtime"
  dockerfile_hash = fileexists(local.dockerfile_path) ? filesha256(local.dockerfile_path) : "missing"

  rendered_nginx_conf = templatefile("${path.module}/templates/nginx.conf.tftpl", {
    domain_name     = var.domain_name
    normalized_path = local.normalized_path
  })
  nginx_conf_hash = sha256(local.rendered_nginx_conf)
}

# Auto-generated secrets persisted in Terraform state so no manual DB/JWT secrets are needed in GitHub
resource "random_password" "postgres_password" {
  length  = 32
  special = false
}

resource "random_password" "jwt_secret" {
  length  = 64
  special = false
}

resource "local_file" "nginx_conf" {
  content  = local.rendered_nginx_conf
  filename = "${path.module}/.generated/default.conf"
}

# 1. Bootstrap Hostinger VPS (idempotently install Docker, open firewall ports, prepare directories)
resource "terraform_data" "vps_bootstrap" {
  triggers_replace = [
    var.vps_host,
    var.vps_user,
  ]

  connection {
    type        = "ssh"
    host        = var.vps_host
    user        = var.vps_user
    port        = var.vps_ssh_port
    private_key = file(var.vps_ssh_private_key_path)
    timeout     = "2m"
  }

  provisioner "remote-exec" {
    inline = [
      "set -euo pipefail",
      "if ! command -v docker >/dev/null 2>&1; then curl -fsSL https://get.docker.com | sh; fi",
      "systemctl enable --now docker || service docker start || true",
      "mkdir -p /opt/gymloop/web /opt/gymloop/server /opt/gymloop/nginx /opt/gymloop/terraform",
      "if command -v ufw >/dev/null 2>&1 && ufw status | grep -q 'Status: active'; then ufw allow 22/tcp && ufw allow 80/tcp && ufw allow 443/tcp; fi",
    ]
  }
}

# 2. Upload pre-compiled artifacts & rendered Nginx config, build lightweight JRE runtime image on VPS
resource "terraform_data" "deploy_artifacts" {
  depends_on = [
    terraform_data.vps_bootstrap,
    local_file.nginx_conf,
  ]

  triggers_replace = [
    local.server_hash,
    local.webapp_hash,
    local.dockerfile_hash,
    local.nginx_conf_hash,
    var.release_tag,
  ]

  connection {
    type        = "ssh"
    host        = var.vps_host
    user        = var.vps_user
    port        = var.vps_ssh_port
    private_key = file(var.vps_ssh_private_key_path)
    timeout     = "3m"
  }

  provisioner "file" {
    source      = var.server_artifact_path
    destination = "/opt/gymloop/server/server-dist.tar.gz"
  }

  provisioner "file" {
    source      = local.dockerfile_path
    destination = "/opt/gymloop/server/Dockerfile.runtime"
  }

  provisioner "file" {
    source      = var.webapp_artifact_path
    destination = "/opt/gymloop/web/webapp-dist.tar.gz"
  }

  provisioner "file" {
    source      = local_file.nginx_conf.filename
    destination = "/opt/gymloop/nginx/default.conf"
  }

  provisioner "remote-exec" {
    inline = [
      "set -euo pipefail",
      "rm -rf /opt/gymloop/server/dist && mkdir -p /opt/gymloop/server/dist",
      "tar -xzf /opt/gymloop/server/server-dist.tar.gz -C /opt/gymloop/server/dist",
      "docker build -f /opt/gymloop/server/Dockerfile.runtime -t gymloop-server:${var.release_tag} /opt/gymloop/server",
      "find /opt/gymloop/web -mindepth 1 ! -name 'webapp-dist.tar.gz' -delete",
      "tar -xzf /opt/gymloop/web/webapp-dist.tar.gz -C /opt/gymloop/web",
      "rm -f /opt/gymloop/web/webapp-dist.tar.gz /opt/gymloop/server/server-dist.tar.gz",
    ]
  }
}

# 3. Declarative Docker Network, Volumes & Containers managed over SSH by Terraform
resource "docker_network" "gymloop" {
  name       = "gymloop-net"
  depends_on = [terraform_data.vps_bootstrap]
}

resource "docker_volume" "postgres_data" {
  name       = "gymloop-pgdata"
  depends_on = [terraform_data.vps_bootstrap]
}

resource "docker_image" "postgres" {
  name         = "postgres:16-alpine"
  keep_locally = true
  depends_on   = [terraform_data.vps_bootstrap]
}

resource "docker_container" "postgres" {
  name    = "gymloop-postgres"
  image   = docker_image.postgres.image_id
  restart = "unless-stopped"

  env = [
    "POSTGRES_DB=gymloop",
    "POSTGRES_USER=gymloop",
    "POSTGRES_PASSWORD=${random_password.postgres_password.result}",
  ]

  volumes {
    volume_name    = docker_volume.postgres_data.name
    container_path = "/var/lib/postgresql/data"
  }

  networks_advanced {
    name = docker_network.gymloop.name
  }

  healthcheck {
    test     = ["CMD-SHELL", "pg_isready -U gymloop -d gymloop"]
    interval = "5s"
    timeout  = "5s"
    retries  = 10
  }
}

resource "docker_container" "server" {
  name       = "gymloop-server"
  image      = "gymloop-server:${var.release_tag}"
  restart    = "unless-stopped"
  depends_on = [docker_container.postgres, terraform_data.deploy_artifacts]

  env = [
    "PORT=8080",
    "DATABASE_URL=jdbc:postgresql://gymloop-postgres:5432/gymloop",
    "DATABASE_USER=gymloop",
    "DATABASE_PASSWORD=${random_password.postgres_password.result}",
    "POSTGRES_URL=jdbc:postgresql://gymloop-postgres:5432/gymloop",
    "POSTGRES_USER=gymloop",
    "POSTGRES_PASSWORD=${random_password.postgres_password.result}",
    "JWT_SECRET=${random_password.jwt_secret.result}",
  ]

  networks_advanced {
    name = docker_network.gymloop.name
  }

  healthcheck {
    test         = ["CMD-SHELL", "curl -fsS http://localhost:8080/health || curl -fsS http://localhost:8080/ || exit 1"]
    interval     = "10s"
    timeout      = "5s"
    retries      = 5
    start_period = "15s"
  }
}

resource "docker_image" "nginx" {
  name         = "nginx:1.27-alpine"
  keep_locally = true
  depends_on   = [terraform_data.vps_bootstrap]
}

resource "docker_container" "nginx" {
  name       = "gymloop-nginx"
  image      = docker_image.nginx.image_id
  restart    = "unless-stopped"
  depends_on = [docker_container.server, terraform_data.deploy_artifacts]

  ports {
    internal = 80
    external = 80
  }

  volumes {
    host_path      = "/opt/gymloop/nginx/default.conf"
    container_path = "/etc/nginx/conf.d/default.conf"
    read_only      = true
  }

  volumes {
    host_path      = "/opt/gymloop/web"
    container_path = "/usr/share/nginx/html"
    read_only      = true
  }

  networks_advanced {
    name = docker_network.gymloop.name
  }

  # Trigger container reload/recreation whenever Nginx config or web bundle changes
  labels {
    label = "gymloop.nginx_conf_hash"
    value = local.nginx_conf_hash
  }

  labels {
    label = "gymloop.webapp_hash"
    value = local.webapp_hash
  }
}
