Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$projectRoot = Split-Path -Parent $PSScriptRoot
$envFile = Join-Path $projectRoot ".env"
$composeFile = Join-Path $PSScriptRoot "docker-compose.yml"

if (-not (Test-Path -LiteralPath $envFile)) {
    throw ".env was not found. Copy .env.example to .env and check its values."
}

if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
    throw "Docker was not found. Install and start Docker Desktop."
}

docker compose version | Out-Null
if ($LASTEXITCODE -ne 0) {
    throw "Docker Compose is unavailable. Check the Docker Desktop installation."
}

docker compose --project-directory $projectRoot --env-file $envFile -f $composeFile up -d --build --wait
if ($LASTEXITCODE -ne 0) {
    throw "Containers failed to start. Check that Docker Desktop is running."
}

Write-Host "System started. Open the address configured by APP_PORT in .env."
