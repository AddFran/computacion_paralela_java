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

*(Alternativa universal si construiste en el Docker local del host):*

```bash
minikube image load proyecto-paralela-master:1.0
minikube image load proyecto-paralela-worker:1.0
```
