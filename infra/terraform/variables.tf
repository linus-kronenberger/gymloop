variable "vps_host" {
  description = "Public IP address or hostname of the Hostinger VPS."
  type        = string

  validation {
    condition     = length(trimspace(var.vps_host)) > 0
    error_message = "vps_host must not be empty."
  }
}

variable "vps_user" {
  description = "SSH user on the Hostinger VPS (Hostinger default: root)."
  type        = string
  default     = "root"
}

variable "vps_ssh_port" {
  description = "SSH port on the Hostinger VPS."
  type        = number
  default     = 22
}

variable "vps_ssh_private_key_path" {
  description = "Path to the private SSH key used by Terraform and the Docker SSH provider."
  type        = string
}

variable "domain_name" {
  description = "Optional domain name for Nginx server_name (default '_' responds on VPS IP)."
  type        = string
  default     = "_"
}

variable "app_base_path" {
  description = "URL path where Nginx serves the GymLoop web app (e.g. '/' or '/gymloop')."
  type        = string
  default     = "/"

  validation {
    condition     = startswith(var.app_base_path, "/")
    error_message = "app_base_path must start with '/'."
  }
}

variable "server_artifact_path" {
  description = "Path to the pre-compiled Ktor server tarball built in CI."
  type        = string
  default     = "../../dist/server-dist.tar.gz"
}

variable "webapp_artifact_path" {
  description = "Path to the pre-compiled Compose WasmJS web app tarball built in CI."
  type        = string
  default     = "../../dist/webapp-dist.tar.gz"
}

variable "release_tag" {
  description = "Release tag (e.g. Git SHA) used for the runtime server Docker image."
  type        = string
  default     = "latest"
}
