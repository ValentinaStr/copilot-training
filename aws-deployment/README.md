# AWS EC2 Deployment Guide (Free Tier)

Deploy Currency Exchange Service on AWS EC2 t2.micro (Free Tier - 750 hours/month).

## Prerequisites

- AWS Account with Free Tier eligibility
- AWS CLI configured (optional)
- SSH key pair created in AWS EC2

## Quick Start

### 1. Launch EC2 Instance

**AWS Console:**
1. Go to EC2 → Launch Instance
2. Select **Amazon Linux 2023** or **Ubuntu 22.04 LTS**
3. Instance type: **t2.micro** (Free Tier eligible)
4. Key pair: Select or create new
5. Network settings:
   - Allow SSH (port 22) from your IP
   - Allow HTTP (port 8080) from 0.0.0.0/0
6. Storage: 8 GB gp3 (Free Tier: 30 GB)
7. Launch instance

**Security Group Rules:**
```
Type        Protocol    Port    Source
SSH         TCP         22      Your IP (e.g., 1.2.3.4/32)
Custom TCP  TCP         8080    0.0.0.0/0
```

### 2. Connect to EC2

```bash
# Download your key pair (mykey.pem)
chmod 400 mykey.pem

# Connect to instance
ssh -i mykey.pem ec2-user@<EC2-PUBLIC-IP>

# For Ubuntu:
ssh -i mykey.pem ubuntu@<EC2-PUBLIC-IP>
```

### 3. Run Setup Script

```bash
# Download setup script
curl -O https://raw.githubusercontent.com/ValiantsinaStr/currency-exchange-service/main/aws-deployment/ec2-setup.sh

# Make executable
chmod +x ec2-setup.sh

# Run setup
./ec2-setup.sh
```

**What the script does:**
1. Updates system packages
2. Installs Docker + Docker Compose
3. Installs Java 21
4. Installs Git
5. Clones repository
6. Starts PostgreSQL and Redis containers
7. Builds and starts the application

### 4. Access Application

**Swagger UI:**
```
http://<EC2-PUBLIC-IP>:8080/swagger-ui/index.html
```

**Health Check:**
```
http://<EC2-PUBLIC-IP>:8080/actuator/health
```

**Default Credentials:**
- `admin` / `password` (ADMIN role)
- `premium` / `password` (PREMIUM_USER role)
- `user` / `password` (USER role)

## Manual Deployment

If you prefer manual setup:

### 1. Install Dependencies

```bash
# Amazon Linux 2023
sudo yum update -y
sudo yum install -y docker git java-21-amazon-corretto
sudo systemctl start docker
sudo systemctl enable docker
sudo usermod -a -G docker ec2-user

# Install Docker Compose
sudo curl -L "https://github.com/docker/compose/releases/download/v2.23.0/docker-compose-$(uname -s)-$(uname -m)" -o /usr/local/bin/docker-compose
sudo chmod +x /usr/local/bin/docker-compose

# Log out and back in for docker group
exit
```

### 2. Clone and Build

```bash
git clone https://github.com/ValiantsinaStr/currency-exchange-service.git
cd currency-exchange-service

# Build application
./mvnw clean package -DskipTests
```

### 3. Start Infrastructure

```bash
# Start PostgreSQL and Redis
docker-compose -f docker-compose-aws.yml up -d

# Check containers
docker ps
```

### 4. Run Application

```bash
# Run with AWS profile
java -jar -Dspring.profiles.active=aws target/currency-exchange-service-*.jar

# Or run in background
nohup java -jar -Dspring.profiles.active=aws target/currency-exchange-service-*.jar > app.log 2>&1 &
```

## Monitoring

### Check Application Status

```bash
# View logs
tail -f app.log

# Check if running
ps aux | grep java

# Health endpoint
curl http://localhost:8080/actuator/health
```

### Check Docker Containers

```bash
# List containers
docker ps

# PostgreSQL logs
docker logs currency-postgres

# Redis logs
docker logs currency-redis
```

## Resource Management (t2.micro: 1 vCPU, 1GB RAM)

**Memory allocation:**
- PostgreSQL: 256 MB
- Redis: 128 MB
- Application: ~400 MB
- System: ~200 MB
- **Total**: ~984 MB (fits in 1 GB)

**Configuration optimizations** (in `application-aws.yml`):
- Tomcat threads: 50 (vs 200 default)
- HikariCP pool: 5 connections (vs 10 default)
- Redis pool: 5 active (vs 8 default)

## Troubleshooting

### Out of Memory Errors

```bash
# Check memory usage
free -h

# Reduce JVM heap
java -Xmx512m -jar target/currency-exchange-service-*.jar
```

### Port 8080 Already in Use

```bash
# Find process
sudo lsof -i :8080

# Kill process
kill -9 <PID>
```

### Docker Permission Denied

```bash
# Add user to docker group
sudo usermod -a -G docker $USER

# Log out and back in
exit
```

### Application Not Starting

```bash
# Check logs
tail -100 app.log

# Check Java version
java -version  # Should be 21

# Check Docker containers
docker ps -a
```

## Stopping Application

```bash
# Find Java process
ps aux | grep java

# Stop application
kill <PID>

# Stop Docker containers
docker-compose -f docker-compose-aws.yml down
```

## Cost Optimization

**Free Tier Limits (12 months):**
- EC2 t2.micro: 750 hours/month (1 instance 24/7)
- EBS: 30 GB (we use 8 GB)
- Data transfer: 15 GB out/month

**Tips to stay free:**
1. Use only 1 t2.micro instance
2. Stop instance when not needed
3. Monitor data transfer usage
4. Delete unused EBS volumes

**Estimated costs after Free Tier:**
- t2.micro: ~$8.50/month
- EBS 8 GB: ~$0.80/month
- **Total**: ~$9.30/month

## Upgrading to Production

For production workload, consider:
1. **Elastic Load Balancer** - High availability
2. **RDS PostgreSQL** - Managed database (t3.micro ~$13/month)
3. **ElastiCache Redis** - Managed cache (~$13/month)
4. **Auto Scaling** - Handle traffic spikes
5. **CloudWatch** - Monitoring and alerts

## Security Recommendations

1. **Restrict SSH access** to your IP only
2. **Use IAM roles** instead of access keys
3. **Enable CloudWatch logs** for monitoring
4. **Regular security updates**:
   ```bash
   sudo yum update -y
   ```
5. **Use HTTPS** with Let's Encrypt certificate
6. **Change default passwords** in database

## Support

- GitHub Issues: https://github.com/ValiantsinaStr/currency-exchange-service/issues
- Documentation: See `/docs` folder
- Swagger API: http://your-ec2-ip:8080/swagger-ui/index.html
