# Generate SSH key pair in AWS
resource "aws_key_pair" "deployer" {
  key_name   = var.ec2_key_name
  public_key = tls_private_key.ssh.public_key_openssh
}

# Generate private key
resource "tls_private_key" "ssh" {
  algorithm = "RSA"
  rsa_bits  = 4096
}

# Save private key locally
resource "local_file" "private_key" {
  content         = tls_private_key.ssh.private_key_pem
  filename        = "${path.module}/currency-exchange-key.pem"
  file_permission = "0600"
}

# Output private key path
output "ssh_private_key_path" {
  value       = local_file.private_key.filename
  description = "Path to SSH private key"
}
