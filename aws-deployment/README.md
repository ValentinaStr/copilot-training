# AWS Deployment - Currency Exchange Service

> **Educational Project** - Simplified deployment for learning purposes using AWS Free Tier

## Quick Start (5 Minutes)

```bash
# 1. Setup infrastructure (automated)
cd aws-deployment
cp .env.example .env
# Edit .env: set DB_PASSWORD
pwsh setup-aws-infrastructure.ps1

# 2. Deploy application (automated)
bash deploy.sh

# 3. Access application
curl http://<EC2_IP>:8080/actuator/health
```

## Architecture

```
Internet → EC2 t2.micro (Spring Boot) → RDS PostgreSQL
           ↓
         Local Redis (on EC2)
```

**Free Tier Resources:**
- EC2 t2.micro (1GB RAM) - 750h/month
- RDS db.t3.micro PostgreSQL - 750h/month, 20GB storage
- No ElastiCache (use local Redis to stay 100% free)

## Prerequisites

1. **AWS Account** - https://aws.amazon.com (Free Tier eligible)
2. **AWS CLI** - Install and configure:
   ```bash
   aws configure
   # Enter: Access Key, Secret Key, Region (us-east-1), Format (json)
   ```
3. **Local Tools** - Java 21, Maven, Git

---

## Deployment Methods

### Option 1: Terraform (Recommended for Learning IaC)

```bash
cd aws-deployment/terraform
terraform init
terraform plan
terraform apply  # Creates all AWS resources

# Then deploy app
cd ..
bash deploy.sh
```

### Option 2: PowerShell Script (Windows Quick Setup)

```powershell
cd aws-deployment
cp .env.example .env
# Edit .env: DB_PASSWORD, EC2_KEY_NAME
pwsh setup-aws-infrastructure.ps1
bash deploy.sh
```

### Option 3: GitHub Actions (Auto-Deploy on Push)

See `.github/workflows/deploy-aws.yml` - push to `main` branch auto-deploys!

---

## Quick Setup Guide

### Step 1: Configure Environment

```bash
cd aws-deployment
cp .env.example .env
```

**Edit `.env`** - only 3 required fields:
```properties
AWS_REGION=us-east-1
EC2_KEY_NAME=my-key
DB_PASSWORD=MySecurePass123!
```

### Step 2: Create AWS Infrastructure

**Option A: Terraform (Recommended)**
```bash
cd terraform
terraform init
terraform apply -auto-approve
```

**Option B: PowerShell Script**
```powershell
pwsh setup-aws-infrastructure.ps1
```

**Wait 5-7 minutes** - RDS takes time to provision.

### Step 3: Deploy Application

```bash
bash deploy.sh
```

Auto-builds JAR, uploads to EC2, restarts service, runs health check.

### Step 4: Test Application

```bash
# Health check
curl http://<EC2_IP>:8080/actuator/health

# Swagger UI
http://<EC2_IP>:8080/swagger-ui/index.html
# Login: admin / password
```

---

## Disabling Redis (100% Free Tier)

ElastiCache Redis is **NOT** Free Tier eligible (~$15/month). Use local Redis instead:

**Already configured in `ec2-user-data.sh`** - installs Redis 6 on EC2 automatically.

**application-aws.yml** already points to:
```yaml
spring:
  data:
    redis:
      host: localhost  # Uses local Redis on EC2
      port: 6379
```

**No additional configuration needed!** Application will use in-memory cache + local Redis.

---

## Managing Your Deployment

### View Logs

```bash
ssh -i ~/.ssh/<key>.pem ec2-user@<EC2_IP>
sudo journalctl -u currency-exchange -f
```

### Restart Service

```bash
ssh -i ~/.ssh/<key>.pem ec2-user@<EC2_IP>
sudo systemctl restart currency-exchange
```

### Cleanup (Delete Everything)

**Terraform:**
```bash
cd aws-deployment/terraform
terraform destroy -auto-approve
```

**PowerShell Script:**
```powershell
# Terminate EC2
aws ec2 terminate-instances --instance-ids <ID>

# Delete RDS
aws rds delete-db-instance --db-instance-identifier currency-db --skip-final-snapshot

# Clean up VPC, security groups, subnets automatically via AWS Console
```

**Cost after Free Tier:** ~$25/month (EC2 + RDS)

---

## Troubleshooting

| Problem | Solution |
|---------|----------|
| App won't start | `ssh ec2-user@<IP>` → `sudo journalctl -u currency-exchange -n 100` |
| Can't connect to RDS | Check security group allows port 5432 from EC2 |
| Out of memory | Already optimized for t2.micro (-Xmx768m) |
| Health check fails | Wait 2-3 min for EC2 user-data to complete, check logs |

---

## GitHub Actions Auto-Deploy

See `.github/workflows/deploy-aws.yml` - automatically deploys on push to `main` branch.

**Setup:**
1. Create GitHub Secrets (Settings → Secrets → Actions):
   - `AWS_ACCESS_KEY_ID`
   - `AWS_SECRET_ACCESS_KEY`
   - `EC2_PUBLIC_IP`
   - `EC2_SSH_KEY` (private key content)
   - `DB_HOST`
   - `DB_PASSWORD`

2. Push to `main` → GitHub Actions builds JAR, SSHs to EC2, restarts service

**Simple workflow for educational projects** - no production-grade features like blue/green deployment.

---

## Learning Resources

- [AWS Free Tier](https://aws.amazon.com/free/)
- [Terraform Tutorial](https://learn.hashicorp.com/terraform)
- [GitHub Actions Docs](https://docs.github.com/en/actions)
- [Spring Boot Deployment](https://spring.io/guides/gs/spring-boot/)

