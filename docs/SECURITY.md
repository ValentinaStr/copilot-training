# Security Policy

## Supported Versions
Latest `main` branch.

## Reporting a Vulnerability
Email: security@example.com (replace with real contact).
Include:
- Description and potential impact
- Steps to reproduce or PoC
- Affected versions / commit SHA
- Suggested remediation if known

Please allow 5 business days for initial response.

## Disclosure
Do not open public issues for sensitive vulnerabilities before coordinated disclosure. We will provide CVE attribution where applicable.

## Dependencies
We run OWASP Dependency Check before releases. High / Critical CVEs block a release.

## Secrets
Never commit secrets. Use environment variables / Docker secrets.
