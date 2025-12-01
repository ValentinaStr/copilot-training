#!/bin/bash
# EC2 User Data Script for Currency Exchange Service
# This script runs automatically when EC2 instance is launched
# Amazon Linux 2023 AMI

# Logging
exec > >(tee /var/log/user-data.log)
exec 2>&1

echo "=== Starting Currency Exchange Service Setup ==="
date

# Update system
echo "Updating system packages..."
dnf update -y || echo "Warning: dnf update had issues, continuing..."

# Install Java 21 (Amazon Corretto)
echo "Installing Amazon Corretto 21..."
dnf install -y java-21-amazon-corretto-devel || { echo "ERROR: Java installation failed"; exit 1; }

# Verify Java installation
java -version || { echo "ERROR: Java not found"; exit 1; }

# Install PostgreSQL client (for testing connectivity)
echo "Installing PostgreSQL client..."
dnf install -y postgresql15 || echo "Warning: PostgreSQL client install failed"

# Install Redis (optional, for local caching if not using ElastiCache)
echo "Installing Redis..."
dnf install -y redis6 || echo "Warning: Redis install failed"
systemctl enable redis6 || true
systemctl start redis6 || echo "Warning: Redis failed to start"

# Create application directory
echo "Creating application directory..."
mkdir -p /opt/currency-exchange
mkdir -p /var/log/currency-exchange

# Create application user
echo "Creating application user..."
useradd -r -s /bin/false currency-app || true
chown -R currency-app:currency-app /opt/currency-exchange
chown -R currency-app:currency-app /var/log/currency-exchange

# Download application JAR from S3
echo "Downloading application JAR from S3..."
aws s3 cp s3://currency-exchange-artifacts-184588785958/app/currency-exchange-service.jar /opt/currency-exchange/app.jar || { echo "ERROR: JAR download failed"; exit 1; }
chown currency-app:currency-app /opt/currency-exchange/app.jar
chmod 644 /opt/currency-exchange/app.jar
ls -lh /opt/currency-exchange/app.jar
echo "JAR downloaded successfully"

# Create application configuration with DB credentials
echo "Creating application configuration..."
cat > /opt/currency-exchange/application-aws.yml <<'EOF'
spring:
  profiles:
    active: aws
  datasource:
    url: jdbc:postgresql://currency-exchange-db.cova0ywq0572.us-east-1.rds.amazonaws.com:5432/currency
    username: currency_admin
    password: ${DB_PASSWORD}
    driver-class-name: org.postgresql.Driver
  jpa:
    hibernate:
      ddl-auto: validate
    properties:
      hibernate:
        dialect: org.hibernate.dialect.PostgreSQLDialect
  liquibase:
    change-log: classpath:db/changelog/master.xml
    enabled: true
  data:
    redis:
      host: localhost
      port: 6379

server:
  port: 8080
  tomcat:
    threads:
      max: 50

rates:
  external:
    exchangerate-host:
      enabled: true
      base-url: https://api.exchangerate-host.com
    fixer-io:
      enabled: false

logging:
  level:
    root: INFO
    com.example.currency: DEBUG
  file:
    name: /var/log/currency-exchange/application.log
EOF

chown currency-app:currency-app /opt/currency-exchange/application-aws.yml

# Create systemd service file
echo "Creating systemd service..."
cat > /etc/systemd/system/currency-exchange.service <<'EOF'
[Unit]
Description=Currency Exchange Service
After=network.target

[Service]
Type=simple
User=currency-app
Group=currency-app
WorkingDirectory=/opt/currency-exchange

# JVM settings optimized for t2.micro (1GB RAM)
Environment="JAVA_OPTS=-Xmx768m -Xms512m -XX:MaxMetaspaceSize=256m -XX:+UseG1GC -XX:MaxGCPauseMillis=200"

# Application settings
Environment="SPRING_PROFILES_ACTIVE=aws"
Environment="SERVER_PORT=8080"

ExecStart=/usr/bin/java $JAVA_OPTS \
  -jar /opt/currency-exchange/app.jar \
  --spring.config.additional-location=/opt/currency-exchange/application-aws.yml

# Restart configuration
Restart=on-failure
RestartSec=10
StartLimitBurst=3
StartLimitInterval=60

# Logging
StandardOutput=journal
StandardError=journal
SyslogIdentifier=currency-exchange

# Security
NoNewPrivileges=true
PrivateTmp=true

[Install]
WantedBy=multi-user.target
EOF

# Enable service (will start after JAR is deployed)
systemctl daemon-reload
systemctl enable currency-exchange

# Start application service
echo "Starting Currency Exchange service..."
systemctl start currency-exchange || echo "ERROR: Service failed to start"

# Wait for application to start
echo "Waiting 15 seconds for application to start..."
sleep 15

# Check service status
echo "=== Service Status ==="
systemctl status currency-exchange --no-pager || true

# Check if app is responding
echo "=== Health Check ==="
curl -f http://localhost:8080/actuator/health || echo "Health check failed (app may still be starting)"

# Configure firewall (if enabled)
echo "Configuring firewall..."
if systemctl is-active --quiet firewalld; then
    firewall-cmd --permanent --add-port=8080/tcp
    firewall-cmd --reload
fi

# Install CloudWatch agent (optional, for monitoring)
echo "Skipping CloudWatch agent to avoid conflicts..."

# Create CloudWatch config (skipped)
echo "CloudWatch configuration skipped"

# Install useful utilities
echo "Installing utilities..."
dnf install -y wget htop || true

# Set timezone
echo "Setting timezone to UTC..."
timedatectl set-timezone UTC

# Create deployment helper script
cat > /usr/local/bin/currency-deploy <<'DEPLOY_SCRIPT'
#!/bin/bash
# Helper script for manual deployment

echo "Currency Exchange Service Deployment"
echo "====================================="
echo ""

if [ ! -f /opt/currency-exchange/app.jar ]; then
    echo "ERROR: /opt/currency-exchange/app.jar not found"
    echo "Please upload JAR file first:"
    echo "  scp -i key.pem app.jar ec2-user@IP:/tmp/"
    echo "  sudo mv /tmp/app.jar /opt/currency-exchange/"
    exit 1
fi

echo "Stopping service..."
systemctl stop currency-exchange

echo "Restarting service..."
systemctl start currency-exchange

echo "Checking status..."
sleep 3
systemctl status currency-exchange --no-pager

echo ""
echo "Checking health endpoint..."
sleep 5
curl -f http://localhost:8080/actuator/health || echo "Health check failed"

echo ""
echo "Deployment complete!"
echo "View logs: journalctl -u currency-exchange -f"
DEPLOY_SCRIPT

chmod +x /usr/local/bin/currency-deploy

echo ""
echo "=== Setup Complete ==="
echo "Date: $(date)"
echo "Java Version: $(java -version 2>&1 | head -n 1)"
echo "Redis Status: $(systemctl is-active redis6)"
echo ""
echo "Application Directory: /opt/currency-exchange"
echo "Service Name: currency-exchange.service"
echo ""

# Signal completion
touch /var/log/user-data-complete
echo "User data script completed successfully"
