# MCP Servers Configuration

This project uses Model Context Protocol (MCP) servers to enhance development workflow with AI assistants.

## Configured Servers

### 1. Context7 (`@context7/mcp-server`)
**Purpose**: Provides enhanced context awareness for AI coding assistants.

**Capabilities**:
- Deep codebase understanding
- Semantic code search
- Project structure analysis
- Cross-file reference tracking

**Installation**: Automatically via `npx -y @context7/mcp-server`

**Usage**: Enabled automatically when using compatible AI tools (GitHub Copilot, etc.)

### 2. GitHub (`@modelcontextprotocol/server-github`)
**Purpose**: GitHub API integration for repository operations.

**Capabilities**:
- Create/manage issues
- PR operations (create, review, merge)
- Repository management
- GitHub Actions workflow control
- Branch operations

**Installation**: Automatically via `npx -y @modelcontextprotocol/server-github`

**Configuration Required**:
1. Generate GitHub Personal Access Token:
   - Go to https://github.com/settings/tokens
   - Click "Generate new token (classic)"
   - Select scopes: `repo`, `workflow`, `read:org`
   - Copy token

2. Set environment variable:
   ```powershell
   # Windows PowerShell
   [System.Environment]::SetEnvironmentVariable('GITHUB_PERSONAL_ACCESS_TOKEN', 'your-token-here', 'User')
   
   # Or in current session only
   $env:GITHUB_PERSONAL_ACCESS_TOKEN = "your-token-here"
   ```

   ```bash
   # Linux/macOS
   export GITHUB_PERSONAL_ACCESS_TOKEN="your-token-here"
   
   # Add to ~/.bashrc or ~/.zshrc for persistence
   echo 'export GITHUB_PERSONAL_ACCESS_TOKEN="your-token-here"' >> ~/.bashrc
   ```

3. Restart VS Code to apply changes

**Security**: Token is stored in environment variable, not committed to repository.

## Verification

After configuration, verify MCP servers are available:

1. Open VS Code
2. Check Copilot extension status
3. MCP servers should appear in extension settings under "MCP Servers"

## Available Commands

### GitHub MCP Server Commands
- `github_create_issue` - Create new issue
- `github_create_pr` - Create pull request
- `github_merge_pr` - Merge pull request
- `github_list_branches` - List repository branches
- `github_create_branch` - Create new branch
- `github_trigger_workflow` - Trigger GitHub Actions workflow

### Context7 Commands
- Automatic context injection (no explicit commands needed)
- Works transparently with AI coding assistants

## Troubleshooting

### MCP Server Not Loading
1. Check Node.js is installed: `node --version` (requires v18+)
2. Verify npx is available: `npx --version`
3. Check VS Code logs: View → Output → Select "GitHub Copilot" or "MCP Servers"

### GitHub Token Issues
1. Verify token has correct scopes
2. Check token hasn't expired
3. Ensure environment variable is set: `echo $env:GITHUB_PERSONAL_ACCESS_TOKEN` (PowerShell)

### Permission Errors
- Ensure token has access to the repository
- For organization repos, may need additional permissions

## References
- Context7 MCP Server: https://github.com/context7/mcp-server
- GitHub MCP Server: https://github.com/modelcontextprotocol/servers/tree/main/src/github
- MCP Specification: https://modelcontextprotocol.io/
