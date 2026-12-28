# Guía Paso a Paso de Puesta en Marcha (Docker y Minikube)

Esta guía detalla las herramientas requeridas y los comandos exactos, en orden cronológico, para compilar, contenerizar, desplegar en **Minikube**, escalar los Workers, probar la tolerancia a fallos y validar la consistencia de resultados.

---

## 0. Herramientas a instalar y configurar

1. **JDK 17+** (o JDK 25 con `--release 17`, configurado en `pom.xml`):
   - Windows: instalar Eclipse Temurin JDK 17/21/25 y configurar `JAVA_HOME` + `%JAVA_HOME%\bin` en `PATH`.
   - Verificar: `java -version`
2. **Apache Maven 3.9+**:
   - Windows: descargar Maven, descomprimir y añadir `bin` al `PATH` (o usar `winget install Apache.Maven`).
   - Verificar: `mvn -version`
3. **Docker Desktop** (Windows/macOS) o **Docker Engine** (Linux):
   - En Windows, habilitar backend **WSL 2** y asignar al menos **4 CPU** y **6 GB RAM** en *Settings > Resources*.
   - Verificar (con Docker Desktop abierto): `docker version`
4. **Minikube**:
   - Windows: `winget install Kubernetes.minikube` (o `choco install minikube`).
   - Linux: `curl -LO https://storage.googleapis.com/minikube/releases/latest/minikube-linux-amd64 && sudo install minikube-linux-amd64 /usr/local/bin/minikube`
   - Verificar: `minikube version`
5. **kubectl**:
   - Windows: `winget install Kubernetes.kubectl` (incluido también en Docker Desktop).
   - Verificar: `kubectl version --client`
6. *(Opcional)* **Python 3.10+**: para generar tablas y gráficos ASCII con `scripts/calcular_metricas.py`.

---

## 1. Compilar el proyecto Java con Maven

Ubicarse en la raíz del proyecto (`demo/`) y ejecutar las pruebas unitarias y el empaquetado del JAR ejecutable (`PropertiesLauncher`):

```bash
mvn clean test package
```

*(Opcional)* Generar un nuevo lote de XML (por ejemplo, 10 000 comprobantes) si aún no existe en `data/comprobantes/`:

```bash
java "-Dloader.main=com.zesko.paralela.generator.ComprobanteXmlGenerator" -jar target/demo-1.0-SNAPSHOT.jar 10000
```

Generar la línea base secuencial (`results/resultados_secuencial.csv`):

```bash
java "-Dloader.main=com.zesko.paralela.sequential.SequentialProcessor" -jar target/demo-1.0-SNAPSHOT.jar data/comprobantes/lote-16396749848212716628 results
```

---

## 2. Levantar Minikube y preparar volúmenes de datos

Iniciar el clúster local con recursos suficientes para RabbitMQ, Master y hasta 4 Workers:

```bash
minikube start --driver=docker --cpus=4 --memory=4096mb
minikube status
```

Montar el directorio local `data/` y `results/` hacia el nodo de Minikube para que `hostPath` (`/mnt/paralela/data` y `/mnt/paralela/results`) sea accesible por los Pods.

**Opción A (recomendada — mantener esta terminal abierta durante la demo):**

```bash
# Terminal 1: montar carpeta de entrada
minikube mount ./data:/mnt/paralela/data
```

```bash
# Terminal 2: montar carpeta de resultados
minikube mount ./results:/mnt/paralela/results
```

**Opción B (alternativa si `minikube mount` presenta lentitud en Windows):** copiar el lote directamente dentro del nodo Minikube:

```bash
minikube ssh "sudo mkdir -p /mnt/paralela/data/comprobantes /mnt/paralela/results && sudo chmod -R 777 /mnt/paralela"
minikube cp ./data/comprobantes/lote-16396749848212716628 /mnt/paralela/data/comprobantes/lote-16396749848212716628
```

---

## 3. Construir las imágenes Docker dentro de Minikube

Para evitar `ImagePullBackOff` sin necesidad de subir imágenes a Docker Hub, apuntamos el cliente Docker al daemon interno de Minikube (o cargamos las imágenes con `minikube image load`):

**En PowerShell (Windows):**

```powershell
& minikube -p minikube docker-env --shell powershell | Invoke-Expression
docker build -f Dockerfile.master -t proyecto-paralela-master:1.0 .
docker build -f Dockerfile.worker -t proyecto-paralela-worker:1.0 .
docker images | Select-String "proyecto-paralela"
```

**En Bash (Linux/macOS/Git Bash):**

```bash
eval $(minikube -p minikube docker-env)
docker build -f Dockerfile.master -t proyecto-paralela-master:1.0 .
docker build -f Dockerfile.worker -t proyecto-paralela-worker:1.0 .
docker images | grep proyecto-paralela
```

---

## 4. Despliegue de Manifiestos en Kubernetes

Una vez construidas las imágenes y montados los volúmenes, aplicamos los manifiestos YAML ubicados en la carpeta `k8s/` en el clúster de Minikube:

```bash
# 1. Crear ConfigMaps y Secrets
kubectl apply -f k8s/configmap.yaml
kubectl apply -f k8s/secret.yaml

# 2. Desplegar RabbitMQ y su Service
kubectl apply -f k8s/rabbitmq-deployment.yaml
kubectl apply -f k8s/rabbitmq-service.yaml

# Esperar a que RabbitMQ esté listo (Running y Ready 1/1):
kubectl get pods -w

# 3. Desplegar los Workers (por defecto con P=1 o las réplicas configuradas)
kubectl apply -f k8s/worker-deployment.yaml

# 4. Desplegar el Master
kubectl apply -f k8s/master-deployment.yaml
kubectl apply -f k8s/master-service.yaml
```

Verificar el estado de todos los Pods:
```bash
kubectl get pods
```

---

## 5. Escalado Horizontal de Workers ($P = 1, P = 2, P = 4$)

Para evaluar el rendimiento con diferentes grados de paralelismo, escala el Deployment de los Workers utilizando `kubectl scale`:

```bash
# Escalar a 2 Workers (P = 2)
kubectl scale deployment worker-deployment --replicas=2

# Escalar a 4 Workers (P = 4)
kubectl scale deployment worker-deployment --replicas=4

# Comprobar réplicas activas
kubectl get pods -l app=worker
```

Para observar los logs del Master mientras procesa el lote distribuido:
```bash
kubectl logs -l app=master -f
```

Para observar los logs de los Workers:
```bash
kubectl logs -l app=worker --tail=50 -f
```

---

## 6. Pruebas de Tolerancia a Fallos (Chaos Testing)

Para verificar que el sistema recupera tareas interrumpidas y mantiene la consistencia ante la caída inesperada de un Worker:

1. Inicia el procesamiento de un lote grande (ej. 10 000 o 20 000 comprobantes).
2. Mientras los Workers están procesando activamente, identifica y elimina un Pod de trabajador:
   ```bash
   kubectl get pods -l app=worker
   kubectl delete pod <nombre-del-pod-worker>
   ```
3. Verifica que Kubernetes levante automáticamente un nuevo Pod de reemplazo:
   ```bash
   kubectl get pods -w
   ```
4. Comprueba en los logs del Master y de los nuevos Workers que las tareas no confirmadas (por falta de ACK) fueron reencoladas por RabbitMQ y procesadas exitosamente sin pérdida de datos.

---

## 7. Verificación de Consistencia de Resultados

Una vez que el Master finalice la ejecución distribuida, el archivo `results/resultados_distribuidos.csv` se habrá generado en tu máquina local gracias al volumen montado.

Ejecuta el verificador de consistencia para comprobar que los resultados distribuidos coinciden exactamente bit a bit con la línea base secuencial:

```bash
java "-Dloader.main=com.zesko.paralela.master.ResultConsistencyChecker" -jar target/demo-1.0-SNAPSHOT.jar results/resultados_secuencial.csv results/resultados_distribuidos.csv
```

---

## 8. Automatización de Benchmarks y Métricas

El repositorio incluye scripts automatizados para ejecutar pruebas con diferentes réplicas ($P = 1, P = 2, P = 4$) y calcular métricas de rendimiento (Speedup $S_p$, Eficiencia $E_p$ y Throughput):

- **En PowerShell (Windows):**
  ```powershell
  ./scripts/benchmark.ps1
  python scripts/calcular_metricas.py
  ```
- **En Bash (Linux/macOS/Git Bash):**
  ```bash
  ./scripts/benchmark.sh
  python scripts/calcular_metricas.py
  ```

