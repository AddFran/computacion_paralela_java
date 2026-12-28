<#
.SYNOPSIS
    Ejecuta pruebas de rendimiento (Módulo 12): Secuencial + Distribuido (P=1, 2, 4) en Kubernetes/Minikube.
.EXAMPLE
    .\scripts\benchmark.ps1
#>
param(
    [string]$DataDir = "data/comprobantes/lote-16396749848212716628",
    [string]$ResultsDir = "results",
    [int[]]$ReplicasList = @(1, 2, 4)
)

$ErrorActionPreference = "Stop"
New-Item -ItemType Directory -Force -Path $ResultsDir | Out-Null

Write-Host "==================================================" -ForegroundColor Cyan
Write-Host "  MÓDULO 12 - BENCHMARK SECUENCIAL Y DISTRIBUIDO" -ForegroundColor Cyan
Write-Host "==================================================" -ForegroundColor Cyan

# 1. Compilar JAR si no existe
if (-not (Test-Path "target/demo-1.0-SNAPSHOT.jar")) {
    Write-Host "[1/4] Compilando proyecto con Maven..."
    mvn -q package -DskipTests
}

# 2. Ejecutar referencia secuencial
Write-Host "[2/4] Ejecutando SequentialProcessor..."
$seqOutput = & java "-Dloader.main=com.zesko.paralela.sequential.SequentialProcessor" -jar "target/demo-1.0-SNAPSHOT.jar" $DataDir $ResultsDir | Tee-Object -Variable seqLines
$seqText = $seqLines -join "`n"

$totalComprobantes = 10000
if ($seqText -match "Total de comprobantes:\s*(\d+)") {
    $totalComprobantes = [int]$Matches[1]
}
$tiempoSeq = 0.0
if ($seqText -match "Tiempo total:\s*([\d.,]+)\s*segundos") {
    $tiempoSeq = [double]($Matches[1] -replace ",", ".")
}
$throughputSeq = if ($tiempoSeq -gt 0) { $totalComprobantes / $tiempoSeq } else { 0 }

Write-Host ("Secuencial -> N={0}, T_seq={1:F4} s, Throughput={2:F2} comp/s" -f $totalComprobantes, $tiempoSeq, $throughputSeq) -ForegroundColor Green

$resultados = @()
$resultados += [PSCustomObject]@{
    Modo = "Secuencial"
    Workers_P = 0
    Comprobantes = $totalComprobantes
    Tiempo_s = [Math]::Round($tiempoSeq, 4)
    Speedup_vs_P1 = "-"
    Speedup_vs_Seq = 1.00
    Eficiencia_Ep = "-"
    Throughput_comp_s = [Math]::Round($throughputSeq, 2)
    Consistencia = "Referencia"
}

$t1 = $null

# 3. Pruebas distribuidas en Kubernetes
foreach ($p in $ReplicasList) {
    Write-Host "`n[3/4] Ejecutando prueba distribuida con P=$p Worker(s)..." -ForegroundColor Yellow

    kubectl scale deployment worker-deployment --replicas=$p | Out-Null
    kubectl rollout status deployment/worker-deployment --timeout=120s | Out-Null

    # Purgar resultados previos en Minikube y reiniciar Master para ejecutar el lote limpio
    $rmPod = kubectl get pods -l app=rabbitmq -o jsonpath="{.items[0].metadata.name}"
    kubectl exec $rmPod -- rabbitmqctl purge_queue tareas.queue 2>$null | Out-Null
    kubectl exec $rmPod -- rabbitmqctl purge_queue resultados.queue 2>$null | Out-Null

    kubectl rollout restart deployment/master-deployment | Out-Null
    kubectl rollout status deployment/master-deployment --timeout=120s | Out-Null

    $masterPod = kubectl get pods -l app=master -o jsonpath="{.items[0].metadata.name}"
    Write-Host "Esperando consolidación en pod $masterPod..."

    $tp = $null
    $maxWaitSec = 600
    $elapsed = 0
    while ($elapsed -lt $maxWaitSec) {
        $logs = kubectl logs $masterPod 2>$null
        $joined = $logs -join "`n"
        if ($joined -match "Tiempo total distribuido \(Tp\):\s*([\d.,]+)\s*segundos") {
            $tp = [double]($Matches[1] -replace ",", ".")
            break
        }
        Start-Sleep -Seconds 2
        $elapsed += 2
    }

    if ($null -eq $tp) {
        throw "Timeout esperando la consolidación del Master para P=$p"
    }

    # Copiar resultados_distribuidos.csv desde el Pod Master y verificar consistencia
    $distCsv = Join-Path $ResultsDir ("resultados_distribuidos_P{0}.csv" -f $p)
    kubectl cp ("{0}:/app/results/resultados_distribuidos.csv" -f $masterPod) $distCsv

    & java "-Dloader.main=com.zesko.paralela.master.ResultConsistencyChecker" -jar "target/demo-1.0-SNAPSHOT.jar" (Join-Path $ResultsDir "resultados_secuencial.csv") $distCsv
    $consistente = if ($LASTEXITCODE -eq 0) { "OK (100%)" } else { "DIFERENCIA" }

    if ($p -eq 1 -or $null -eq $t1) {
        $t1 = $tp
    }

    $sp = if ($tp -gt 0 -and $t1) { $t1 / $tp } else { 0 }
    $spSeq = if ($tp -gt 0) { $tiempoSeq / $tp } else { 0 }
    $ep = if ($p -gt 0) { $sp / $p } else { 0 }
    $thr = if ($tp -gt 0) { $totalComprobantes / $tp } else { 0 }

    Write-Host ("P={0} -> Tp={1:F4} s | Sp={2:F2}x | Ep={3:P1} | Throughput={4:F2} comp/s | CSV={5}" -f $p, $tp, $sp, $ep, $thr, $consistente) -ForegroundColor Green

    $resultados += [PSCustomObject]@{
        Modo = "Distribuido"
        Workers_P = $p
        Comprobantes = $totalComprobantes
        Tiempo_s = [Math]::Round($tp, 4)
        Speedup_vs_P1 = [Math]::Round($sp, 3)
        Speedup_vs_Seq = [Math]::Round($spSeq, 3)
        Eficiencia_Ep = [Math]::Round($ep, 3)
        Throughput_comp_s = [Math]::Round($thr, 2)
        Consistencia = $consistente
    }
}

$csvReport = Join-Path $ResultsDir "benchmark_report.csv"
$resultados | Export-Csv -Path $csvReport -NoTypeInformation -Encoding UTF8

Write-Host "`n[4/4] Resumen de rendimiento guardado en $csvReport" -ForegroundColor Cyan
$resultados | Format-Table -AutoSize
