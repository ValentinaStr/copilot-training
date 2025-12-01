# GitHub Actions Deployment Setup

Configure automated deployment to AWS EC2 using GitHub Actions.

## Prerequisites

1. EC2 instance running (see `README.md`)
2. Application deployed manually at least once
3. GitHub repository access

## Setup GitHub Secrets

Go to your repository → Settings → Secrets and variables → Actions → New repository secret

### Required Secrets

1. **EC2_HOST**
   - Description: Public IP or DNS of your EC2 instance
   - Example: `52.12.34.56` or `ec2-52-12-34-56.compute-1.amazonaws.com`
   - How to get:
     ```bash
     # From AWS Console: EC2 → Instances → Select instance → Copy Public IPv4 address
     # Or from EC2 instance:
     curl http://169.254.169.254/latest/meta-data/public-ipv4
     ```

2. **EC2_USER**
   - Description: SSH username for EC2
   - Amazon Linux 2023: `ec2-user`
   - Ubuntu: `ubuntu`
   - Example: `ec2-user`

3. **EC2_SSH_KEY**
   - Description: Private SSH key content
   - Example: Content of your `mykey.pem` file
   - How to get:
     ```bash
     # Copy entire content of your .pem file
     cat mykey.pem
     
     # Should start with:
     # -----BEGIN RSA PRIVATE KEY-----
     # ... (key content)
     # -----END RSA PRIVATE KEY-----
     ```
   - ⚠️ **Important**: Copy the entire file including header and footer

## Setup Workflow

1. **Enable Actions**
   - Go to repository → Actions tab
   - Click "I understand my workflows, go ahead and enable them"

2. **Verify workflow file**
   - Check `.github/workflows/deploy-aws.yml` exists
   - Commit and push if created locally

## Deployment Process

### Manual Deployment

1. Go to **Actions** tab in GitHub
2. Select **Deploy to AWS EC2** workflow
3. Click **Run workflow** button
4. Select environment: `production` or `staging`
5. Click **Run workflow**

### Workflow Steps

The deployment workflow:
1. ✅ Checks out code
2. ✅ Sets up Java 21
3. ✅ Builds application (Maven package)
4. ✅ Uploads JAR to EC2 via SCP
5. ✅ Stops old application on EC2
6. ✅ Starts new version
7. ✅ Verifies health endpoint
8. ✅ Reports deployment status

**Duration**: ~5-7 minutes

## Testing Deployment

### Local Testing (Before First Deployment)

```bash
# Test SSH connection
ssh -i mykey.pem ec2-user@<EC2-HOST>

# Test SCP
echo "test" > test.txt
scp -i mykey.pem test.txt ec2-user@<EC2-HOST>:/home/ec2-user/
```

### After Deployment

```bash
# Check application logs on EC2
ssh -i mykey.pem ec2-user@<EC2-HOST>
tail -f /home/ec2-user/currency-exchange-service/app.log

# Test health endpoint
curl http://<EC2-HOST>:8080/actuator/health

# Test Swagger UI
# Open in browser: http://<EC2-HOST>:8080/swagger-ui/index.html
```

## Troubleshooting

### Deployment Failed - SSH Connection

**Error**: `Permission denied (publickey)`

**Solution**:
1. Check EC2_SSH_KEY secret contains full private key
2. Verify EC2_USER is correct (`ec2-user` or `ubuntu`)
3. Check EC2 Security Group allows SSH from GitHub Actions IPs

```bash
# Test SSH manually
ssh -i mykey.pem ec2-user@<EC2-HOST>
```

### Deployment Failed - Health Check

**Error**: `curl: (7) Failed to connect to <EC2-HOST> port 8080`

**Solution**:
1. Check EC2 Security Group allows port 8080 from 0.0.0.0/0
2. Verify application started:
   ```bash
   ssh -i mykey.pem ec2-user@<EC2-HOST>
   ps aux | grep java
   tail -100 /home/ec2-user/currency-exchange-service/app.log
   ```

### Deployment Successful But Application Not Working

**Check logs**:
```bash
ssh -i mykey.pem ec2-user@<EC2-HOST>
cd /home/ec2-user/currency-exchange-service
tail -200 app.log
```

**Common issues**:
- Database not running: `docker ps` should show postgres
- Redis not running: `docker ps` should show redis
- Out of memory: `free -h`

## Advanced Configuration

### Deploy on Push to Main

Edit `.github/workflows/deploy-aws.yml`:

```yaml
on:
  push:
    branches:
      - main
  workflow_dispatch:
```

### Multiple Environments

1. Create environments in GitHub:
   - Settings → Environments → New environment
   - Create: `production`, `staging`

2. Add environment-specific secrets:
   - `production` → EC2_HOST_PROD, EC2_SSH_KEY_PROD
   - `staging` → EC2_HOST_STAGING, EC2_SSH_KEY_STAGING

3. Update workflow to use environment secrets

### Rollback Strategy

```bash
# SSH to EC2
ssh -i mykey.pem ec2-user@<EC2-HOST>

# List previous versions
ls -lt currency-exchange-service-*.jar

# Stop current version
pkill -f currency-exchange-service

# Start previous version
nohup java -jar -Dspring.profiles.active=aws currency-exchange-service-0.1.0-SNAPSHOT.jar > app.log 2>&1 &
```

## Security Best Practices

1. **Use GitHub Environments**
   - Enable required reviewers for production
   - Set deployment protection rules

2. **Rotate SSH Keys Regularly**
   - Generate new key pair every 90 days
   - Update EC2_SSH_KEY secret

3. **Use Deploy Keys**
   - Instead of personal SSH keys
   - Repository → Settings → Deploy keys

4. **Limit IP Access**
   - Use GitHub Actions IP ranges only
   - See: https://api.github.com/meta

5. **Monitor Deployments**
   - Enable email notifications
   - Use Slack/Discord webhooks

## Monitoring

### GitHub Actions Dashboard

- Repository → Actions tab
- View all workflow runs
- Download logs for failed deployments

### Application Monitoring

```bash
# Real-time logs
ssh -i mykey.pem ec2-user@<EC2-HOST> 'tail -f /home/ec2-user/currency-exchange-service/app.log'

# Metrics
curl http://<EC2-HOST>:8080/actuator/metrics

# Health
curl http://<EC2-HOST>:8080/actuator/health
```

## Cost Considerations

**GitHub Actions Minutes (Free Tier)**:
- 2,000 minutes/month for public repos
- 500 minutes/month for private repos
- Each deployment: ~7 minutes
- **Capacity**: ~285 deployments/month (public) or ~71 (private)

**Recommendation**: Use manual `workflow_dispatch` for controlled deployments

## Next Steps

After successful deployment:
1. ✅ Test all API endpoints
2. ✅ Verify database migrations
3. ✅ Check Redis cache working
4. ✅ Monitor memory usage (`free -h`)
5. ✅ Setup CloudWatch (optional, paid)
6. ✅ Configure domain name (Route53, optional)
7. ✅ Enable HTTPS (Let's Encrypt, recommended)

## Support

- Workflow file: `.github/workflows/deploy-aws.yml`
- GitHub Actions docs: https://docs.github.com/en/actions
- Issue tracker: https://github.com/ValiantsinaStr/currency-exchange-service/issues
