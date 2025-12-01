# AWS Deployment - Currency Exchange Service

> **Educational Project** - AWS Free Tier deployment using Terraform

## Quick Start

```bash
cd aws-deployment/terraform
terraform init
terraform apply -auto-approve  # Creates all AWS resources (10-12 min)
# Access: http://<EC2_IP>:8080/actuator/health
```

## Architecture

```
Internet → EC2 t3.micro (Spring Boot) → RDS PostgreSQL 15
           ↓
         Local Redis (on EC2)
```

**Free Tier Resources (100% free for 12 months):**
- EC2 t3.micro - 750h/month
- RDS db.t3.micro PostgreSQL 15 - 750h/month, 20GB storage
- S3 bucket for JAR artifacts
- Local Redis on EC2 (no ElastiCache cost)

## Prerequisites

- AWS Account with Free Tier eligibility
- AWS CLI configured (`aws configure`)
- Terraform 1.5+

---

## Terraform Deployment

### 1. Configure Variables

```bash
cd aws-deployment/terraform
cp terraform.tfvars.example terraform.tfvars
# Edit terraform.tfvars: set db_password
```

### 2. Deploy Infrastructure

```bash
terraform init
terraform plan
terraform apply -auto-approve
```

**Creates:**
- VPC with 2 subnets (us-east-1a, us-east-1b)
- EC2 t3.micro with automated app deployment
- RDS PostgreSQL 15 (db.t3.micro, 20GB)
- S3 bucket for JAR artifacts
- Security Groups (app: 8080+22, db: 5432)
- IAM roles for SSM Session Manager
- SSH key auto-generated

**Deployment time:** ~12 minutes (RDS takes 10 min)

### 3. Access Application

```bash
# Get EC2 IP from Terraform output
terraform output ec2_public_ip

# Health check
curl http://<EC2_IP>:8080/actuator/health

# Swagger UI
http://<EC2_IP>:8080/swagger-ui/index.html
# Login: admin / password
```

### 4. Cleanup

```bash
terraform destroy -auto-approve
```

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

