Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$projectRoot = Split-Path -Parent $PSScriptRoot
$envFile = Join-Path $projectRoot ".env"
$composeFile = Join-Path $PSScriptRoot "docker-compose.yml"

if (-not (Test-Path -LiteralPath $envFile)) {
    throw "Файл .env не найден. Скопируйте .env.example в .env и проверьте значения."
}

if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
    throw "Команда docker не найдена. Установите и запустите Docker Desktop."
}

docker compose version | Out-Null
if ($LASTEXITCODE -ne 0) {
    throw "Docker Compose недоступен. Проверьте установку Docker Desktop."
}

docker compose --project-directory $projectRoot --env-file $envFile -f $composeFile up -d --build --wait
if ($LASTEXITCODE -ne 0) {
    throw "Не удалось запустить контейнеры. Проверьте, что Docker Desktop запущен."
}

Write-Host "Система запущена: http://localhost:8080/"
