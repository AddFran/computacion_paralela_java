#!/usr/bin/env python3
"""Generador de tablas y gráficos ASCII de rendimiento (Módulo 12)."""
import csv
import sys
from pathlib import Path


def generar_barra(valor: float, max_valor: float, ancho: int = 30) -> str:
    if max_valor <= 0:
        return ""
    largo = int(round((valor / max_valor) * ancho))
    return "█" * max(1, largo)


def main() -> None:
    ruta = Path(sys.argv[1]) if len(sys.argv) > 1 else Path("results/benchmark_report.csv")
    if not ruta.exists():
        print(f"No se encontró {ruta}. Ejecute primero scripts/benchmark.ps1 o benchmark.sh.")
        sys.exit(1)

    with ruta.open("r", encoding="utf-8-sig") as f:
        filas = list(csv.DictReader(f))

    print("\n### Tabla de Rendimiento\n")
    print("| Modo | Workers (P) | N | Tiempo (s) | Speedup (Sp = T1/Tp) | Eficiencia (Ep = Sp/P) | Throughput (comp/s) | Consistencia |")
    print("|---|---:|---:|---:|---:|---:|---:|---|")
    for r in filas:
        print(
            f"| {r['Modo']} | {r['Workers_P']} | {r['Comprobantes']} | {r['Tiempo_s']} | "
            f"{r['Speedup_vs_P1']} | {r['Eficiencia_Ep']} | {r['Throughput_comp_s']} | {r['Consistencia']} |"
        )

    thrs = [float(r["Throughput_comp_s"]) for r in filas]
    max_thr = max(thrs) if thrs else 1.0
    print("\n### Gráfico ASCII de Throughput (comprobantes/s)\n```text")
    for r in filas:
        label = f"{r['Modo']} (P={r['Workers_P']})"
        val = float(r["Throughput_comp_s"])
        print(f"{label:<22} | {generar_barra(val, max_thr)} {val:.2f} comp/s")
    print("```")


if __name__ == "__main__":
    main()
