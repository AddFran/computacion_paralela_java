# PROYECTO DE COMPUTACIÓN PARALELA Y DISTRIBUIDA: Sistema de procesamiento paralelo y distribuido con Java, Docker, RabbitMQ y Kubernetes

Este documento será nuestra guía de desarrollo. Contiene la arquitectura, los módulos, las tecnologías, las funcionalidades y las pruebas que implementaremos, siguiendo un orden progresivo. La idea es que podamos trabajar módulo por módulo sin adelantarnos a etapas que todavía no hemos terminado.

## 1\. Descripción general del proyecto

Desarrollaremos una aplicación distribuida y contenerizada utilizando Java, capaz de procesar entre 10 000 y 50 000 comprobantes XML simulados mediante computación paralela y distribuida. Implementaremos una arquitectura Master-Worker, en la que un nodo coordinador distribuirá las tareas entre múltiples trabajadores que ejecutarán el procesamiento simultáneamente. Utilizaremos RabbitMQ para la comunicación asíncrona, Docker para contenerizar los servicios y Kubernetes para orquestar los contenedores, administrar los Workers y permitir su escalamiento horizontal.

El objetivo principal será conseguir que el procesamiento distribuido sea más rápido que el secuencial, garantizando que no se pierdan ni dupliquen tareas, que los resultados sean consistentes y que el sistema pueda recuperarse ante la caída de un Worker.

## 2\. Tecnologías que utilizaremos

* Java 17: lenguaje principal para desarrollar todos los módulos de la aplicación.
* Maven: administrador de dependencias y construcción del proyecto Java.
* Spring Boot / Spring AMQP: herramientas para implementar los servicios y facilitar la comunicación con RabbitMQ.
* RabbitMQ: broker de mensajería encargado de almacenar, distribuir y gestionar las tareas pendientes.
* Docker: tecnología para construir las imágenes del Master y Worker.
* Kubernetes: plataforma para desplegar, administrar y escalar los contenedores.
* Minikube: entorno local para ejecutar nuestro clúster Kubernetes.
* Git y GitHub: control de versiones y almacenamiento del código fuente.
* JUnit: pruebas para verificar el funcionamiento y la correctitud de los módulos.

## 3\. Desarrollo del proyecto por módulos

Seguiremos el siguiente orden de implementación. Cada módulo deberá funcionar correctamente antes de pasar al siguiente.

### Módulo 1. Preparación del entorno y estructura del proyecto

Configuraremos el entorno de desarrollo con Java, Maven y las herramientas necesarias. Crearemos el proyecto Java, organizaremos los paquetes y prepararemos la estructura inicial del repositorio. Definiremos los modelos de datos que utilizaremos, principalmente Comprobante y Resultado. También prepararemos la configuración básica para que posteriormente podamos incorporar RabbitMQ, Docker y Kubernetes sin modificar innecesariamente toda la estructura.

**Se implemento con exito** Se crearon dos modelos y se comprobaron que funcionan:

Comprobante:

* String id;
* String numeroComprobante;
* String emisor;
* String cliente;
* LocalDate fecha;
* BigDecimal montoTotal;

Resultado:

* String idComprobante;
* boolean exitoso;
* String mensaje;
* BigDecimal montoTotal;

Ademas de definir correctamente toda la estructura de carpetas del proyecto y subirlo a Git.

### Módulo 2. Generador de comprobantes XML

Desarrollaremos un generador automático de comprobantes XML simulados. Este módulo permitirá crear lotes de 10 000 a 50 000 comprobantes con información estructurada, como identificador único, número de comprobante, datos del emisor, datos del cliente, fecha y monto total. Los archivos se utilizarán como entrada para todas nuestras pruebas. Cada comprobante tendrá un identificador único que permitirá controlar su procesamiento y evitar duplicaciones.



\*\*Se implemento con exito\*\* La estructura de los XML generados es la siguiente:


<?xml version="1.0" encoding="UTF-8"?>

<comprobante>
<id>CMP-000001</id>
<numeroComprobante>F0001-00000001</numeroComprobante>
<emisor>Empresa ABC S.A.C.</emisor>
<cliente>Comercial Andina S.R.L.</cliente>
<fecha>2026-06-26</fecha>
<montoTotal>16704.10</montoTotal></comprobante>


### Módulo 3. Procesador de comprobantes

Implementaremos la lógica principal del negocio mediante una clase ComprobanteProcessor. Será responsable de leer cada XML, interpretar su contenido, validar los campos requeridos, extraer la información y realizar los cálculos correspondientes. Este módulo será independiente de la arquitectura distribuida, de manera que tanto el procesamiento secuencial como los Workers puedan utilizar exactamente la misma lógica. Esto permitirá garantizar que ambos sistemas produzcan resultados equivalentes.



\*\*Se completo con exito\*\* El procesador funciona perfectamente con los XML generados, procesando todos con éxito.

ComprobanteProcessor.java
- private Document leerXml(File archivo) throws Exception
- private String obtenerValor(Element elemento,String etiqueta)
- private Comprobante convertirComprobante(Document documento)
- private void validaeComprobante(Comprobante comprobante)
- public Resultado procesar(File archivo)

### Módulo 4. Versión secuencial de referencia

Crearemos el programa SequentialProcessor, encargado de procesar todos los comprobantes uno por uno, sin paralelismo ni distribución entre nodos. Registraremos el tiempo total de ejecución, la cantidad de comprobantes procesados y los resultados obtenidos. Esta versión será nuestra referencia para evaluar el rendimiento de la solución distribuida. También permitirá comprobar posteriormente que los resultados de ambas implementaciones coincidan exactamente.

**Se completo con exito** Se implemento este modulo *SequentialProcessor* junto con:

- private List<Path> obtenerArchivosXML() throws IOException
- private void guardarResultados(List<Resultado> resultados) throws IOException
- private String escaparCSV(String valor) 
- private void mostrarResumen(int total,int exitosos,int fallidos,double tiempoSegundos)
- public void procesarTodos() throws IOException

Cabe mencionar que todos los resultados songuardados en la carpeta /results en el archivo resultados_secuencial.csv con esta estructura: 

idComprobante,exitoso,mensaje,montoTotal
"CMP-000001",true,"Comprobante procesado correctamente",16704.10
...

### Módulo 5. Implementación de RabbitMQ y comunicación asíncrona

Incorporaremos RabbitMQ como intermediario de comunicación entre el Master y los Workers. Configuraremos las colas de mensajes y las conexiones desde Java utilizando Spring AMQP o el cliente Java de RabbitMQ. El Master podrá publicar tareas sin esperar a que los Workers terminen de procesarlas, mientras que los Workers consumirán los mensajes conforme estén disponibles. Implementaremos confirmaciones de procesamiento (ACK), reconocimiento de mensajes y mecanismos de reintento para recuperar tareas que no hayan terminado correctamente.

**Se completo con exito** Incorporamos RabbitMQ como intermediario de mensajería para permitir la futura comunicación entre el Master y los Workers. Configuramos Spring Boot 4.2.1 con Java 17 como versión objetivo (utilizando JDK 25 para ejecutar Maven), mediante las dependencias spring-boot-starter-rabbitmq, spring-boot-starter-jackson y spring-boot-starter-test; esta última incorporación de Jackson 3 fue necesaria para solucionar el error de inicialización de JacksonJsonMessageConverter. Implementamos RabbitMQConfig.java para declarar la cola principal tareas.queue, la cola de mensajes fallidos tareas.dlq, sus exchanges y routing keys, además de configurar RabbitTemplate y el convertidor JSON. Creamos TaskMessage.java como estructura de los mensajes, MessageProducer.java para publicar tareas de manera asíncrona y MessageConsumer.java para recibirlas mediante @RabbitListener. También configuramos el reconocimiento automático de mensajes (ACK), los reintentos de procesamiento (hasta tres intentos, con intervalos progresivos) y el envío de mensajes que agotan los reintentos a la Dead Letter Queue (DLQ). Comprobamos el funcionamiento mediante MessageDemoRunner.java, enviando mensajes de prueba exitosos y fallidos, y verificamos la persistencia de las colas y los mensajes. Finalmente, dejamos preparada la infraestructura de mensajería que reutilizaremos en los siguientes módulos: el módulo 6 implementará el Master para generar, identificar, publicar y supervisar las tareas, mientras que el módulo 7 implementará los Workers que consumirán los mensajes y utilizarán el ComprobanteProcessor desarrollado anteriormente para procesar los comprobantes XML.

### Módulo 6. Implementación del Master

Desarrollaremos MasterApplication, que será el coordinador de toda la aplicación distribuida. Se encargará de recibir el lote de comprobantes, generar las tareas individuales, asignar identificadores únicos, publicarlas en RabbitMQ y realizar el seguimiento del procesamiento. También será responsable de recibir o consultar los resultados generados por los Workers, verificar que todas las tareas hayan terminado y consolidar los resultados finales. El Master deberá controlar el avance del procesamiento y detectar tareas pendientes o fallidas.

**Se completo con exito**
Se implementó el Master como coordinador del sistema distribuido, utilizando Java, Spring Boot y RabbitMQ. Este componente genera tareas individuales a partir de los comprobantes XML, les asigna identificadores únicos, las registra y publica en RabbitMQ sin esperar a que sean procesadas. Además, incorporamos un mecanismo de seguimiento mediante TaskTracker, que controla los estados de las tareas (pendientes, publicadas, exitosas y fallidas), almacena los resultados completos recibidos y evita contabilizar respuestas duplicadas. También implementamos MasterResultListener para recibir los resultados enviados por los futuros Workers y ResultConsolidator para generar el archivo results/resultados_distribuidos.csv cuando todas las tareas del lote hayan terminado. Se agregó el control de cierre del envío mediante finalizarEnvioTareas(), evitando consolidaciones prematuras. El Master ya publicó correctamente un lote de 10 000 tareas en RabbitMQ y su infraestructura está preparada para recibir resultados; sin embargo, todavía no se ha comprobado el procesamiento completo porque los Workers se implementarán en el módulo 7.
Clases, atributos y métodos importantes
- MasterApplication.java: aplicación principal del Master. Se ejecuta utilizando el perfil master.
- MasterService.java: coordina la generación, registro y publicación de las tareas.
- MasterRunner.java: inicia el proceso del Master.
- TaskTracker.java: administra el estado y los resultados de las tareas.
  - estados: mapa concurrente que relaciona cada taskId con su estado.
  - resultados: mapa concurrente que almacena los objetos TaskResultMessage.
  - tareasPublicadas: conjunto que evita contabilizar publicaciones duplicadas.
  - exitosas, fallidas: contadores atómicos.
  - registrarTarea(String taskId).
  - marcarPublicada(String taskId).
  - registrarResultado(TaskResultMessage resultado).
  - marcarCompletada(String taskId, boolean exitoso): método de compatibilidad; no almacena resultados completos.
  - finalizarEnvioTareas(): indica que el Master terminó de publicar el lote.
  - getResultados(), getTotalTareas(), getTotalResultados(), getPendientes(), getExitosas(), getFallidas(), getPublicadas().
  - todasCompletadas(): comprueba que el lote fue cerrado y que todas las tareas tienen resultado.
- TaskResultMessage.java: estructura de los resultados enviados por los Workers.
  - taskId, idComprobante, exitoso, mensaje, montoTotal.
- MasterResultListener.java: recibe los resultados desde RabbitMQ mediante @RabbitListener y los registra en TaskTracker.
  - recibirResultado(TaskResultMessage resultado).
  - mostrarProgreso().
- ResultConsolidator.java: genera el CSV final cuando todas las tareas tienen resultado.
  - consolidarSiCompleto().
  - guardarResultados().
  - escaparCSV(String valor).
  - mostrarResumen().
- RabbitMQConfig.java: configura las colas, exchanges, routing keys y conversión JSON. Debe contemplar la cola de resultados.
- application.properties: propiedad configurada para identificar la cola de resultados:
  - app.rabbitmq.result-queue=tareas.resultados.queue.
- MessageProducer.java: publica las tareas en RabbitMQ.
- TaskMessage.java: estructura de los mensajes de tareas enviados a los Workers.
Consideraciones fundamentales para los siguientes módulos
- El paquete raíz real del proyecto es com.zesko.paralela, no com.proyecto.zesko.paralela.
- El Worker deberá publicar objetos TaskResultMessage en tareas.resultados.queue, utilizando exactamente los atributos definidos.
- El Worker debe reutilizar ComprobanteProcessor del módulo 3; no debemos duplicar la lógica de procesamiento XML.
- Los resultados deben conservar la estructura CSV: idComprobante,exitoso,mensaje,montoTotal, igual que resultados_secuencial.csv.
- RabbitMQ ya cuenta con mecanismos de ACK, reintentos de hasta tres intentos y Dead Letter Queue (tareas.dlq).

### Módulo 7. Implementación de los Workers

Desarrollaremos WorkerApplication, que será ejecutado por cada nodo trabajador. Cada Worker se conectará a RabbitMQ, recibirá tareas de manera asíncrona, utilizará ComprobanteProcessor para procesar los comprobantes y generará los resultados correspondientes. Una vez completado correctamente el procesamiento, confirmará el mensaje mediante ACK. Todos los Workers ejecutarán el mismo código, pero podrán trabajar simultáneamente en diferentes tareas. La cantidad de Workers no estará definida de manera fija en el código, sino que dependerá de la configuración del despliegue.

### Módulo 8. Sincronización, exclusión mutua y consistencia de resultados

Implementaremos los mecanismos necesarios para evitar condiciones de carrera, duplicaciones y resultados inconsistentes. Utilizaremos identificadores únicos por comprobante, operaciones atómicas, restricciones de unicidad y almacenamiento transaccional para registrar los resultados. También controlaremos que una misma tarea no se contabilice más de una vez, incluso si RabbitMQ vuelve a entregarla después de un fallo. El Master consolidará los resultados únicamente cuando las tareas correspondientes estén completadas. La solución deberá garantizar que el resultado final distribuido coincida exactamente con el obtenido mediante la versión secuencial.

### Módulo 9. Tolerancia a fallos y recuperación de Workers

Probaremos el comportamiento del sistema ante la caída inesperada de un Worker. Simularemos el fallo eliminando un Pod mediante kubectl delete pod. Kubernetes deberá detectar que falta una réplica y crear un nuevo Pod para reemplazarla. RabbitMQ deberá volver a entregar las tareas que no hayan recibido confirmación de procesamiento. Implementaremos los mecanismos necesarios para que las tareas puedan recuperarse sin pérdida de información ni duplicación de resultados. Verificaremos que el procesamiento termine correctamente incluso después de la caída y recuperación de un trabajador.

### Módulo 10. Contenerización con Docker

Crearemos los archivos Dockerfile.master y Dockerfile.worker para empaquetar los servicios Java en imágenes reproducibles y ligeras. Configuraremos las variables de entorno necesarias para establecer las conexiones con RabbitMQ y otros parámetros de ejecución, evitando direcciones IP y configuraciones fijas dentro del código. Construiremos las imágenes y probaremos su funcionamiento de manera independiente. También prepararemos la imagen o configuración correspondiente para RabbitMQ utilizando su imagen oficial.

### Módulo 11. Despliegue y orquestación con Kubernetes

Prepararemos el directorio /k8s con los manifiestos YAML necesarios para desplegar toda la aplicación. Crearemos los Deployments del Master, Workers y RabbitMQ; los Services para permitir la comunicación y el descubrimiento de servicios; y los ConfigMaps para administrar la configuración de los componentes. También estableceremos límites y solicitudes de CPU y memoria mediante resources. Utilizaremos Minikube como entorno local y configuraremos el escalamiento horizontal de los Workers para ejecutar las pruebas con P = 1, P = 2 y P = 4 réplicas.

### Módulo 12. Pruebas de rendimiento y análisis de resultados

Realizaremos pruebas utilizando los mismos lotes de comprobantes tanto en la versión secuencial como en la distribuida. Mediremos los tiempos de ejecución para diferentes cantidades de Workers y calcularemos los indicadores de rendimiento. Evaluaremos el tiempo de ejecución (T\_p), el Speedup (S\_p = T\_1/T\_p), la eficiencia (E\_p = S\_p/P) y el Throughput (cantidad de tareas procesadas por segundo). Elaboraremos tablas y gráficos comparativos para analizar cómo influye el número de Workers, el overhead de comunicación, el balanceo de carga y los recursos disponibles en el rendimiento general.

### Módulo 13. Integración final, documentación y sustentación

Integraremos todos los módulos y verificaremos que la aplicación funcione correctamente desde el generador de comprobantes hasta la consolidación de resultados. Organizaremos el repositorio Git con el código Java, los archivos Docker, los manifiestos Kubernetes, el generador de datos y las instrucciones de ejecución. Elaboraremos un informe técnico de máximo cinco páginas que incluya el diagrama de arquitectura, los mecanismos de sincronización y tolerancia a fallos, las tablas, los gráficos de rendimiento y las conclusiones. Finalmente, prepararemos una sustentación de diez minutos en la que desplegaremos el sistema desde cero, ejecutaremos pruebas con uno y cuatro Workers y demostraremos la caída y recuperación de un Pod.

## 4\. Arquitectura final que construiremos

La arquitectura completa tendrá los siguientes componentes:

1. Generador de datos: crea los comprobantes XML de prueba.
2. Master: coordina y distribuye las tareas.
3. RabbitMQ: almacena y distribuye los mensajes de manera asíncrona.
4. Workers: procesan simultáneamente los comprobantes.
5. Almacenamiento de resultados: conserva los resultados de forma consistente y evita duplicaciones.
6. Kubernetes: administra los Pods, los servicios y el escalamiento de los Workers.
7. Docker: proporciona las imágenes contenerizadas de los componentes.

## 5\. Estructura prevista del repositorio

proyecto-distribuido/
│
├── pom.xml
├── src/
│   └── main/java/com/proyecto/zesko/paralela
│       ├── master/
│       ├── worker/
│       ├── sequential/
│       ├── messaging/
│       ├── processing/
│       └── model/
│
├── Dockerfile.master
├── Dockerfile.worker
│
├── k8s/
│   ├── master-deployment.yaml
│   ├── master-service.yaml
│   ├── worker-deployment.yaml
│   ├── rabbitmq-deployment.yaml
│   ├── rabbitmq-service.yaml
│   └── configmap.yaml
│
├── data/
│   └── comprobantes/
│
├── results/
│
├── README.md
└── .gitignore

La estructura podrá ampliarse para incorporar pruebas, persistencia, métricas y documentación conforme avance el desarrollo.

## 6\. Metodología de trabajo que seguiremos

Trabajaremos estrictamente módulo por módulo, sin saltarnos etapas. Para cada módulo seguiremos esta dinámica:

1. Explicaremos qué vamos a construir y por qué es necesario.
2. Identificaremos las clases, archivos y dependencias que necesitamos.
3. Implementaremos el código Java paso a paso, explicando su funcionamiento.
4. Ejecutaremos pruebas para verificar que funciona.
5. Corregiremos errores antes de continuar.
6. Una vez terminado, pasaremos al siguiente módulo.

No implementaremos RabbitMQ antes de tener funcionando el procesamiento básico, ni Docker antes de tener los servicios Java funcionando localmente, ni Kubernetes antes de tener las imágenes preparadas.

Nuestra primera tarea será desarrollar el Módulo 1: preparación del entorno y estructura del proyecto Java. A partir de ahí construiremos todo progresivamente, manteniendo la arquitectura y los objetivos definidos en este documento.

