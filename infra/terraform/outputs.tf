locals {
  public_host = var.domain_name == "_" ? var.vps_host : var.domain_name
}

output "app_url" {
  description = "Public URL of the deployed GymLoop web application."
  value       = "http://${local.public_host}${local.normalized_path}"
}

output "api_health_url" {
  description = "Public URL of the GymLoop backend health endpoint via Nginx."
  value       = "http://${local.public_host}/health"
}

output "nginx_container_name" {
  description = "Name of the running Nginx reverse proxy container."
  value       = docker_container.nginx.name
}

output "server_container_name" {
  description = "Name of the running Ktor API server container."
  value       = docker_container.server.name
}

output "postgres_container_name" {
  description = "Name of the running PostgreSQL database container."
  value       = docker_container.postgres.name
}
