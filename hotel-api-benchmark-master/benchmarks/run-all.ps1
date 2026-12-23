<#
    Rejoue la campagne complete (4 protocoles x 3 tailles x paliers de charge).

    Prerequis : l'application doit tourner (java -jar target/hotel-api-benchmark.jar),
                k6 dans le PATH, ghz dans le PATH.

    Usage : .\benchmarks\run-all.ps1 [-Duree 20]
#>
param([int]$Duree = 20)

$ErrorActionPreference = 'Stop'
$racine = Split-Path $PSScriptRoot -Parent
Set-Location $racine

Write-Host "== 1/3 REST, SOAP, GraphQL (k6) ==" -ForegroundColor Cyan
$env:DUREE = "${Duree}s"
node "$PSScriptRoot\..\scripts\campaign-k6.js"

Write-Host "== 2/3 gRPC (ghz) ==" -ForegroundColor Cyan
node "$PSScriptRoot\..\scripts\campaign-grpc.js"

Write-Host "== 3/3 Rapport ==" -ForegroundColor Cyan
node "$PSScriptRoot\..\scripts\build-report.js"

Write-Host ""
Write-Host "Termine. Voir results/RAPPORT.md" -ForegroundColor Green
