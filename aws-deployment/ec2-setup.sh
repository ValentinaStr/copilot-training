#!/bin/bash
# EC2 Setup Script for Currency Exchange Service
# AWS Free Tier: t2.micro (1 vCPU, 1GB RAM)
# OS: Amazon Linux 2023 or Ubuntu 22.04 LTS

set -e

echo "========================================="
echo "Currency Exchange Service - EC2 Setup"
echo "AWS Free Tier (t2.micro)"
echo "========================================="

# Update system
echo "[1/8] Updating system packages..."
sudo yum update -y || sudo apt-get update -y

# Install Docker
echo "[2/8] Installing Docker..."
if command -v yum &> /dev/null; then
    # Amazon Linux 2023
    sudo yum install -y docker
    sudo systemctl start docker
    sudo systemctl enable docker
    sudo usermod -a -G docker ec2-user
else
    # Ubuntu
    sudo apt-get install -y docker.io docker-compose
    sudo systemctl start docker
    sudo systemctl enable docker
    sudo usermod -a -G docker ubuntu
fi

# Install Docker Compose
echo "[3/8] Installing Docker Compose..."
sudo curl -L "https://github.com/docker/compose/releases/download/v2.23.0/docker-compose-$(uname -s)-$(uname -m)" -o /usr/local/bin/docker-compose
sudo chmod +x /usr/local/bin/docker-compose

# Install Java 21
echo "[4/8] Installing Java 21..."
if command -v yum &> /dev/null; then
    sudo yum install -y java-21-amazon-corretto
else
    sudo apt-get install -y openjdk-21-jdk
fi

# Install Git
echo "[5/8] Installing Git..."
sudo yum install -y git || sudo apt-get install -y git

# Clone repository
echo "[6/8] Cloning repository..."
cd /home/ec2-user || cd /home/ubuntu
git clone https://github.com/ValiantsinaStr/currency-exchange-service.git
cd currency-exchange-service

# Start PostgreSQL and Redis via Docker
echo "[7/8] Starting PostgreSQL and Redis..."
cat > docker-compose-aws.yml <<EOF
version: '3.8'

services:
  postgres:
    image: postgres:15-alpine
    container_name: currency-postgres
    environment:
      POSTGRES_DB: currency
      POSTGRES_USER: currency
      POSTGRES_PASSWORD: currency
    ports:
      - "5432:5432"
    volumes:
      - postgres-data:/var/lib/postgresql/data
    restart: unless-stopped
    mem_limit: 256m  # Limit for t2.micro

  redis:
    image: redis:7-alpine
    container_name: currency-redis
    ports:
      - "6379:6379"
    restart: unless-stopped
    mem_limit: 128m  # Limit for t2.micro

volumes:
  postgres-data:
EOF

sudo docker-compose -f docker-compose-aws.yml up -d

# Build and run application
echo "[8/8] Building and starting application..."
./mvnw clean package -DskipTests
nohup java -jar -Dspring.profiles.active=aws target/currency-exchange-service-*.jar > app.log 2>&1 &

echo ""
echo "========================================="
echo "✅ Setup Complete!"
echo "========================================="
echo "Application starting on port 8080..."
echo "Check logs: tail -f app.log"
echo ""
echo "Swagger UI: http://$(curl -s http://169.254.169.254/latest/meta-data/public-ipv4):8080/swagger-ui/index.html"
echo "Health: http://$(curl -s http://169.254.169.254/latest/meta-data/public-ipv4):8080/actuator/health"
echo ""
echo "Default credentials:"
echo "  admin/password (ADMIN)"
echo "  premium/password (PREMIUM_USER)"
echo "  user/password (USER)"
echo "========================================="
