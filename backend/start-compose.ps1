$projectRoot = Split-Path -Parent $PSScriptRoot
$envFile = Join-Path $projectRoot ".env"
$composeFile = Join-Path $PSScriptRoot "docker-compose.yml"

docker compose --env-file $envFile -f $composeFile up -d --build --wait
