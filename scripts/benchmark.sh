#!/usr/bin/env bash
set -euo pipefail

DATA_DIR="${1:-data/comprobantes/lote-16396749848212716628}"
RESULTS_DIR="${2:-results}"
mkdir -p "$RESULTS_DIR"

echo "=================================================="
echo "  MÓDULO 12 - BENCHMARK SECUENCIAL Y DISTRIBUIDO"
echo "=================================================="

if [ ! -f "target/demo-1.0-SNAPSHOT.jar" ]; then
  echo "[1/4] Compilando proyecto con Maven..."
  mvn -q package -DskipTests
fi

echo "[2/4] Ejecutando SequentialProcessor..."
SEQ_LOG=$(java -Dloader.main=com.zesko.paralela.sequential.SequentialProcessor \
  -jar target/demo-1.0-SNAPSHOT.jar "$DATA_DIR" "$RESULTS_DIR")
echo "$SEQ_LOG"

TOTAL=$(echo "$SEQ_LOG" | grep -E "Total de comprobantes:" | awk '{print $NF}')
T_SEQ=$(echo "$SEQ_LOG" | grep -E "Tiempo total:" | awk '{print $3}' | tr ',' '.')

REPORT_CSV="$RESULTS_DIR/benchmark_report.csv"
echo "Modo,Workers_P,Comprobantes,Tiempo_s,Speedup_vs_P1,Speedup_vs_Seq,Eficiencia_Ep,Throughput_comp_s,Consistencia" > "$REPORT_CSV"
THR_SEQ=$(awk -v n="$TOTAL" -v t="$T_SEQ" 'BEGIN { printf "%.2f", (t>0 ? n/t : 0) }')
echo "Secuencial,0,$TOTAL,$T_SEQ,-,1.00,-,$THR_SEQ,Referencia" >> "$REPORT_CSV"

T1=""
for P in 1 2 4; do
  echo ""
  echo "[3/4] Ejecutando prueba distribuida con P=$P Worker(s)..."
  kubectl scale deployment worker-deployment --replicas="$P"
  kubectl rollout status deployment/worker-deployment --timeout=120s

  RM_POD=$(kubectl get pods -l app=rabbitmq -o jsonpath="{.items[0].metadata.name}")
  kubectl exec "$RM_POD" -- rabbitmqctl purge_queue tareas.queue >/dev/null 2>&1 || true
  kubectl exec "$RM_POD" -- rabbitmqctl purge_queue resultados.queue >/dev/null 2>&1 || true

  kubectl rollout restart deployment/master-deployment
  kubectl rollout status deployment/master-deployment --timeout=120s
  MASTER_POD=$(kubectl get pods -l app=master -o jsonpath="{.items[0].metadata.name}")

  TP=""
  for _ in $(seq 1 300); do
    LOGS=$(kubectl logs "$MASTER_POD" 2>/dev/null || true)
    if echo "$LOGS" | grep -q "Tiempo total distribuido (Tp):"; then
      TP=$(echo "$LOGS" | grep "Tiempo total distribuido (Tp):" | tail -n 1 | awk '{print $5}' | tr ',' '.')
      break
    fi
    sleep 2
  done

  if [ -z "$TP" ]; then
    echo "ERROR: Timeout esperando consolidación del Master para P=$P" >&2
    exit 1
  fi

  DIST_CSV="$RESULTS_DIR/resultados_distribuidos_P${P}.csv"
  kubectl cp "${MASTER_POD}:/app/results/resultados_distribuidos.csv" "$DIST_CSV"

  CONSIST="OK (100%)"
  if ! java -Dloader.main=com.zesko.paralela.master.ResultConsistencyChecker \
    -jar target/demo-1.0-SNAPSHOT.jar "$RESULTS_DIR/resultados_secuencial.csv" "$DIST_CSV"; then
    CONSIST="DIFERENCIA"
  fi

  if [ -z "$T1" ]; then
    T1="$TP"
  fi

  SP=$(awk -v t1="$T1" -v tp="$TP" 'BEGIN { printf "%.3f", (tp>0 ? t1/tp : 0) }')
  SP_SEQ=$(awk -v ts="$T_SEQ" -v tp="$TP" 'BEGIN { printf "%.3f", (tp>0 ? ts/tp : 0) }')
  EP=$(awk -v sp="$SP" -v p="$P" 'BEGIN { printf "%.3f", (p>0 ? sp/p : 0) }')
  THR=$(awk -v n="$TOTAL" -v tp="$TP" 'BEGIN { printf "%.2f", (tp>0 ? n/tp : 0) }')

  echo "P=$P -> Tp=${TP}s | Sp=${SP}x | Ep=${EP} | Throughput=${THR} comp/s | CSV=${CONSIST}"
  echo "Distribuido,$P,$TOTAL,$TP,$SP,$SP_SEQ,$EP,$THR,$CONSIST" >> "$REPORT_CSV"
done

echo ""
echo "[4/4] Reporte generado en $REPORT_CSV"
cat "$REPORT_CSV"
