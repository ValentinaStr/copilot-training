# GitHub Actions Workflows

## Available Workflows

### 1. Deploy to AWS (`deploy-aws.yml`)

Automatically deploys application to AWS EC2 when you push to `main` branch.

**Setup Instructions:**

1. Go to GitHub repository → Settings → Secrets and variables → Actions
2. Click "New repository secret" and add:

| Secret Name | Value | Example |
|-------------|-------|---------|
| `AWS_ACCESS_KEY_ID` | Your AWS access key | `AKIAIOSFODNN7EXAMPLE` |
| `AWS_SECRET_ACCESS_KEY` | Your AWS secret key | `wJalrXUtnFEMI/K7MDENG/bPxRfiCYEXAMPLEKEY` |
| `EC2_PUBLIC_IP` | EC2 instance IP | `54.123.45.67` |
| `EC2_SSH_KEY` | Private key content | (paste content of `.pem` file) |
| `DB_HOST` | RDS endpoint | `currency-db.xxx.us-east-1.rds.amazonaws.com` |
| `DB_PASSWORD` | RDS password | `YourSecurePassword123!` |

3. Push to `main` branch or trigger manually:
   - Go to Actions tab → Deploy to AWS → Run workflow

**What it does:**
- ✅ Builds JAR with Maven
- ✅ Uploads JAR to EC2 via SCP
- ✅ Restarts Spring Boot service
- ✅ Runs health check (12 attempts)
- ✅ Reports success/failure

**Educational Project Note:** This is a simplified deployment for learning purposes. Production deployments would include:
- Blue/green deployment
- Database migrations
- Rollback strategy
- Smoke tests
- Slack/email notifications

### 2. Quality Gates (`quality-gates.yml`)

Runs on every PR and push:
- ✅ Maven tests
- ✅ Checkstyle
- ✅ PMD
- ✅ Jacoco coverage (≥80%)
- ✅ PIT mutation testing (≥70%)

**No setup required** - runs automatically!

## Local Testing

Test deployment locally before pushing:

```bash
# Set environment variables
export EC2_PUBLIC_IP="54.123.45.67"
export EC2_SSH_KEY="$(cat ~/.ssh/currency-exchange-key.pem)"
export DB_HOST="your-rds-endpoint.amazonaws.com"
export DB_PASSWORD="YourPassword"

# Run deploy script
cd aws-deployment
bash deploy.sh
```

## Troubleshooting

**Error: Permission denied (publickey)**
- Check `EC2_SSH_KEY` secret contains full private key (including BEGIN/END lines)

**Error: Health check failed**
- SSH into EC2: `ssh -i key.pem ec2-user@<IP>`
- Check logs: `sudo journalctl -u currency-exchange -n 100`

**Error: Cannot connect to database**
- Verify `DB_HOST` points to RDS endpoint (without port)
- Check security group allows EC2 → RDS on port 5432
