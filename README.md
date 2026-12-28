# Sistema Distribuido de Procesamiento de Comprobantes XML

Proyecto universitario de **Computación Paralela y Distribuida** implementado con **Java 17**, **Spring Boot 4.2.1**, **RabbitMQ**, **Docker** y **Kubernetes (Minikube)** bajo arquitectura **Master–Worker**.

## Arquitectura

- **Generador (`ComprobanteXmlGenerator`)**: crea lotes de 10 000 a 50 000 comprobantes XML en `data/comprobantes/`.
- **Referencia secuencial (`SequentialProcessor`)**: procesa el lote en un único hilo y genera `results/resultados_secuencial.csv`.
- **Master (`MasterApplication`)**: perfil `master`; lee el lote XML, publica tareas en `tareas.queue`, escucha resultados en `resultados.queue`, garantiza idempotencia en `TaskTracker` y consolida `results/resultados_distribuidos.csv` en `ResultConsolidator`.
- **Workers (`WorkerApplication`)**: perfil `worker`; consumen de `tareas.queue`, reutilizan `ComprobanteProcessor`, envían `TaskResultMessage` a `resultados.exchange` y confirman ACK tras publicar el resultado.
- **Verificador (`ResultConsistencyChecker`)**: certifica equivalencia exacta entre `resultados_secuencial.csv` y `resultados_distribuidos.csv`.

## Estructura del repositorio

```text
demo/
├── pom.xml
├── Dockerfile.master
├── Dockerfile.worker
├── docker-compose.yml
├── .dockerignore
├── .gitignore
├── k8s/
│   ├── configmap.yaml
│   ├── secret.yaml
│   ├── rabbitmq-deployment.yaml
│   ├── rabbitmq-service.yaml
│   ├── master-deployment.yaml
│   ├── master-service.yaml
│   └── worker-deployment.yaml
├── scripts/
│   ├── benchmark.ps1
│   ├── benchmark.sh
│   └── calcular_metricas.py
├── src/
│   ├── main/java/com/zesko/paralela/...
│   ├── main/resources/application.properties
│   └── test/java/com/zesko/paralela/...
├── data/comprobantes/
├── results/
├── GUIA_DESPLIEGUE.md
└── INFORME_FINAL.md
```

## Inicio rápido

```bash
# 1. Compilar y ejecutar pruebas unitarias
mvn clean test package

# 2. Procesamiento secuencial de referencia
java "-Dloader.main=com.zesko.paralela.sequential.SequentialProcessor" -jar target/demo-1.0-SNAPSHOT.jar

# 3. Verificación de consistencia CSV
java "-Dloader.main=com.zesko.paralela.master.ResultConsistencyChecker" -jar target/demo-1.0-SNAPSHOT.jar results/resultados_secuencial.csv results/resultados_distribuidos.csv
```

Para el despliegue paso a paso en Docker y Minikube, consultar **`GUIA_DESPLIEGUE.md`**. Para el análisis técnico y sustentación, consultar **`INFORME_FINAL.md`**.
