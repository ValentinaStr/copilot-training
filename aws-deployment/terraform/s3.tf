# S3 Bucket for application deployment (Free Tier: 5GB storage, 20k GET, 2k PUT requests/month)
resource "aws_s3_bucket" "app_artifacts" {
  bucket = "${var.project_name}-artifacts-${data.aws_caller_identity.current.account_id}"

  tags = {
    Name = "${var.project_name}-artifacts"
  }
}

resource "aws_s3_bucket_versioning" "app_artifacts" {
  bucket = aws_s3_bucket.app_artifacts.id
  versioning_configuration {
    status = "Enabled"
  }
}

# Block public access
resource "aws_s3_bucket_public_access_block" "app_artifacts" {
  bucket = aws_s3_bucket.app_artifacts.id

  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}

# Get current AWS account ID
data "aws_caller_identity" "current" {}

# IAM policy for EC2 to access S3
resource "aws_iam_role_policy" "s3_access" {
  name = "${var.project_name}-s3-access"
  role = aws_iam_role.ec2_role.id

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect = "Allow"
      Action = [
        "s3:GetObject",
        "s3:ListBucket"
      ]
      Resource = [
        aws_s3_bucket.app_artifacts.arn,
        "${aws_s3_bucket.app_artifacts.arn}/*"
      ]
    }]
  })
}

# Output S3 bucket name
output "s3_bucket_name" {
  description = "S3 bucket for application artifacts"
  value       = aws_s3_bucket.app_artifacts.id
}

# Upload JAR to S3
resource "aws_s3_object" "app_jar" {
  bucket = aws_s3_bucket.app_artifacts.id
  key    = "app/currency-exchange-service.jar"
  source = "${path.module}/../../target/currency-exchange-service-0.1.0-SNAPSHOT.jar"
  etag   = filemd5("${path.module}/../../target/currency-exchange-service-0.1.0-SNAPSHOT.jar")

  tags = {
    Name = "currency-exchange-app-jar"
  }
}
