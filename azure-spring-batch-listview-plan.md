## Architecture Plan: Azure-Containerized Spring Batch Web App with Responsive List View

### Objective
Design and deliver a production-ready Java web application that renders a responsive list view UI, backed by a Spring Boot backend that includes Spring Batch for scheduled/triggered data processing. Package the application as a container image and deploy it to Microsoft Azure using a managed container service.

### Executive Summary
- **Backend**: Java 21, Spring Boot 3.x (Spring Web, Spring Data JPA, Spring Batch, Actuator)
- **Frontend**: Server-side rendered HTML using Thymeleaf + Bootstrap 5 for a responsive, accessible list view
- **Database**: Postgres (local dev can use H2)
- **Batch**: Spring Batch job to ingest/process data on a schedule or on-demand (REST-triggered)
- **Containerization**: Docker multi-stage build (Temurin JDK/JRE)
- **Azure**: Azure Container Registry (ACR) + Azure Container Apps (ACA) or App Service for Containers
- **CI/CD**: GitHub Actions (or Azure DevOps) to build, test, containerize, and deploy

---

### High-Level Architecture

```
+----------------------+            +------------------------+            +------------------------+
|      Browser         |  HTTPS     |     Spring Boot App    |   JDBC     |      PostgreSQL DB     |
|  (Responsive UI)     +----------->+  Web + Thymeleaf View  +---------->+   (Azure Flexible/MI)  |
|  (Bootstrap)         |            |  REST API + Actuator   |            |                        |
+----------------------+            |  Spring Batch          |            +------------------------+
                                      ^          |
                                      |          v
                                   Trigger   Batch Job
                                      |      (Reader->Processor->Writer)
                                      |          |
                                      |          v
                                   Azure Blob (optional for files)

Deployment:  Developer -> CI (build+test) -> Push to ACR -> Deploy to Azure Container Apps
```

Key flows:
- UI: Browser requests `/` -> MVC controller renders Thymeleaf view -> list view pulls paginated items via `/api/items` or server-side rendering.
- Batch: On schedule or REST trigger (`POST /batch/jobs/import`), Spring Batch executes a job to ingest/process and write to DB.

---

### Domain Model (Example)
- **Item**: `id`, `name`, `status`, `createdAt`, `updatedAt`
  - Status enumerations: `NEW`, `PROCESSED`, `FAILED`

---

### API Endpoints (Example)
- `GET /` -> List view page (Thymeleaf)
- `GET /api/items?page=0&size=20&sort=updatedAt,desc` -> Paginated JSON
- `POST /batch/jobs/import` -> Trigger batch import job (returns JobExecution status)
- `GET /actuator/health` -> Liveness/Readiness probes

---

### Build Tooling
Use Maven (shown) or Gradle. Below are essential Maven dependencies.

```xml
<!-- pom.xml (snippets) -->
<properties>
  <java.version>21</java.version>
  <spring.boot.version>3.3.3</spring.boot.version>
</properties>

<dependencies>
  <dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-web</artifactId>
  </dependency>
  <dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-thymeleaf</artifactId>
  </dependency>
  <dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-jpa</artifactId>
  </dependency>
  <dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-batch</artifactId>
  </dependency>
  <dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-actuator</artifactId>
  </dependency>
  <dependency>
    <groupId>org.postgresql</groupId>
    <artifactId>postgresql</artifactId>
    <scope>runtime</scope>
  </dependency>
  <dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-test</artifactId>
    <scope>test</scope>
  </dependency>
  <dependency>
    <groupId>org.springframework.batch</groupId>
    <artifactId>spring-batch-test</artifactId>
    <scope>test</scope>
  </dependency>
</dependencies>
```

---

### Configuration

```yaml
# src/main/resources/application.yml (example)
spring:
  datasource:
    url: jdbc:postgresql://${DB_HOST:localhost}:5432/${DB_NAME:items}
    username: ${DB_USER:postgres}
    password: ${DB_PASSWORD:postgres}
  jpa:
    hibernate:
      ddl-auto: update
    properties:
      hibernate:
        format_sql: true
  batch:
    jdbc:
      initialize-schema: always
server:
  port: ${PORT:8080}
management:
  endpoints:
    web:
      exposure:
        include: health,info
```

---

### Sample Code

```java
// src/main/java/com/example/App.java
package com.example;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class App {
    public static void main(String[] args) {
        SpringApplication.run(App.class, args);
    }
}
```

```java
// src/main/java/com/example/item/Item.java
package com.example.item;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
public class Item {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    @Enumerated(EnumType.STRING)
    private Status status;

    private OffsetDateTime createdAt = OffsetDateTime.now();
    private OffsetDateTime updatedAt = OffsetDateTime.now();

    public enum Status { NEW, PROCESSED, FAILED }

    @PreUpdate
    public void touch() {
        this.updatedAt = OffsetDateTime.now();
    }

    // getters/setters omitted for brevity
}
```

```java
// src/main/java/com/example/item/ItemRepository.java
package com.example.item;

import org.springframework.data.repository.PagingAndSortingRepository;

public interface ItemRepository extends PagingAndSortingRepository<Item, Long> { }
```

```java
// src/main/java/com/example/web/ItemRestController.java
package com.example.web;

import com.example.item.Item;
import com.example.item.ItemRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ItemRestController {
    private final ItemRepository repository;

    public ItemRestController(ItemRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/api/items")
    public Page<Item> getItems(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "updatedAt,desc") String sort
    ) {
        String[] parts = sort.split(",");
        Sort s = parts.length == 2 && parts[1].equalsIgnoreCase("desc")
                ? Sort.by(parts[0]).descending() : Sort.by(parts[0]).ascending();
        return repository.findAll(PageRequest.of(page, size, s));
    }
}
```

```java
// src/main/java/com/example/web/ViewController.java
package com.example.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ViewController {
    @GetMapping("/")
    public String index() {
        return "index"; // resolves to src/main/resources/templates/index.html
    }
}
```

```html
<!-- src/main/resources/templates/index.html -->
<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8"/>
  <meta name="viewport" content="width=device-width, initial-scale=1"/>
  <title>Items</title>
  <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet"/>
  <style>
    .table-wrap { overflow-x: auto; }
  </style>
  <script>
    async function loadItems(page = 0) {
      const res = await fetch(`/api/items?page=${page}&size=20&sort=updatedAt,desc`);
      const data = await res.json();
      const tbody = document.querySelector('#items tbody');
      tbody.innerHTML = '';
      data.content.forEach(item => {
        const tr = document.createElement('tr');
        tr.innerHTML = `<td>${item.id}</td><td>${item.name}</td><td>${item.status}</td>`;
        tbody.appendChild(tr);
      });
      document.getElementById('page').textContent = `${data.number + 1} / ${data.totalPages || 1}`;
      document.getElementById('prev').disabled = data.first;
      document.getElementById('next').disabled = data.last;
      document.getElementById('prev').onclick = () => loadItems(data.number - 1);
      document.getElementById('next').onclick = () => loadItems(data.number + 1);
    }
    window.addEventListener('DOMContentLoaded', () => loadItems());
  </script>
  </head>
<body class="container py-4">
  <h1 class="mb-4">Items</h1>
  <div class="table-wrap">
    <table id="items" class="table table-striped table-hover">
      <thead><tr><th>ID</th><th>Name</th><th>Status</th></tr></thead>
      <tbody></tbody>
    </table>
  </div>
  <div class="d-flex align-items-center gap-2">
    <button id="prev" class="btn btn-outline-secondary">Prev</button>
    <span id="page"></span>
    <button id="next" class="btn btn-outline-secondary">Next</button>
  </div>
  <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
</body>
</html>
```

```java
// src/main/java/com/example/batch/BatchConfiguration.java
package com.example.batch;

import com.example.item.Item;
import com.example.item.ItemRepository;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.EnableBatchProcessing;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.batch.item.data.RepositoryItemWriter;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.batch.item.file.mapping.BeanWrapperFieldSetMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

@Configuration
@EnableBatchProcessing
public class BatchConfiguration {

    @Bean
    public FlatFileItemReader<Item> itemReader() {
        return new FlatFileItemReaderBuilder<Item>()
                .name("itemReader")
                .resource(new ClassPathResource("items.csv"))
                .delimited()
                .names("name", "status")
                .fieldSetMapper(fieldSet -> {
                    Item i = new Item();
                    i.setName(fieldSet.readString("name"));
                    try {
                        i.setStatus(Item.Status.valueOf(fieldSet.readString("status").toUpperCase()));
                    } catch (Exception e) {
                        i.setStatus(Item.Status.NEW);
                    }
                    return i;
                })
                .build();
    }

    @Bean
    public ItemProcessor<Item, Item> itemProcessor() {
        return item -> item; // no-op example; enrich/validate in real life
    }

    @Bean
    public RepositoryItemWriter<Item> itemWriter(ItemRepository repository) {
        RepositoryItemWriter<Item> writer = new RepositoryItemWriter<>();
        writer.setRepository(repository);
        writer.setMethodName("save");
        return writer;
    }

    @Bean
    public Step importStep(StepBuilder stepBuilder, FlatFileItemReader<Item> reader,
                           ItemProcessor<Item, Item> processor, RepositoryItemWriter<Item> writer) {
        return stepBuilder.get("importStep")
                .<Item, Item>chunk(50)
                .reader(reader)
                .processor(processor)
                .writer(writer)
                .build();
    }

    @Bean
    public Job importJob(JobBuilder jobBuilder, Step importStep) {
        return jobBuilder.get("importJob")
                .start(importStep)
                .build();
    }
}
```

```java
// src/main/java/com/example/batch/BatchController.java
package com.example.batch;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BatchController {
    private final JobLauncher jobLauncher;
    private final Job importJob;

    public BatchController(JobLauncher jobLauncher, Job importJob) {
        this.jobLauncher = jobLauncher;
        this.importJob = importJob;
    }

    @PostMapping("/batch/jobs/import")
    public ResponseEntity<String> triggerImport() throws Exception {
        JobParameters params = new JobParametersBuilder()
                .addLong("timestamp", System.currentTimeMillis())
                .toJobParameters();
        jobLauncher.run(importJob, params);
        return ResponseEntity.accepted().body("Import job started");
    }
}
```

---

### Dockerfile (Multi-stage)

```dockerfile
# Dockerfile
FROM maven:3.9-eclipse-temurin-21 AS builder
WORKDIR /app
COPY pom.xml .
RUN mvn -q -e -B -DskipTests dependency:go-offline
COPY src ./src
RUN mvn -q -e -B package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /opt/app
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75"
COPY --from=builder /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
```

---

### Azure Deployment

Prerequisites:
- Azure CLI logged in (`az login`)
- Resource Group and ACR created

```bash
# variables
RESOURCE_GROUP=my-rg
LOCATION=westeurope
ACR_NAME=myacr$RANDOM
APP_NAME=item-list-app

# create resource group and ACR
az group create -n $RESOURCE_GROUP -l $LOCATION
az acr create -n $ACR_NAME -g $RESOURCE_GROUP --sku Basic --admin-enabled true

# build and push image (ACR build avoids needing local Docker)
az acr build -r $ACR_NAME -t $APP_NAME:latest .

# deploy to Azure Container Apps (recommended)
az extension add --name containerapp --upgrade
az provider register --namespace Microsoft.App
az containerapp env create -g $RESOURCE_GROUP -n ${APP_NAME}-env -l $LOCATION
ACR_LOGIN_SERVER=$(az acr show -n $ACR_NAME -g $RESOURCE_GROUP --query loginServer -o tsv)
az containerapp create \
  -g $RESOURCE_GROUP \
  -n $APP_NAME \
  --environment ${APP_NAME}-env \
  --image $ACR_LOGIN_SERVER/$APP_NAME:latest \
  --target-port 8080 \
  --ingress external \
  --registry-server $ACR_LOGIN_SERVER \
  --min-replicas 1 --max-replicas 3 \
  --env-vars DB_HOST=postgres-host DB_NAME=items DB_USER=postgres DB_PASSWORD=secret

# get URL
az containerapp show -g $RESOURCE_GROUP -n $APP_NAME --query properties.configuration.ingress.fqdn -o tsv
```

Alternatively, deploy to App Service for Containers or AKS depending on scale and operational needs.

---

### CI/CD (GitHub Actions)

```yaml
# .github/workflows/ci.yml (simplified)
name: ci
on: [push]
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '21'
      - name: Build
        run: mvn -B -DskipTests package
      - name: Test
        run: mvn -B test
      - name: Azure login
        uses: azure/login@v2
        with:
          creds: ${{ secrets.AZURE_CREDENTIALS }}
      - name: ACR build
        run: |
          az acr build -r ${{ secrets.ACR_NAME }} -t item-list-app:${{ github.sha }} .
```

---

### Observability & Operations
- **Health**: `/actuator/health` for liveness/readiness; configure container probes
- **Metrics**: Micrometer + Azure Monitor (optional)
- **Logging**: JSON logs; aggregate to Azure Log Analytics
- **Security**: Use Azure Key Vault or Container Apps secrets for DB creds; consider Azure AD for auth if needed
- **Scalability**: Increase ACA replicas; consider separating batch workers from web if batch is heavy
- **Data**: Use Flyway for migrations; ensure batch idempotency and retry strategies

---

### Local Development
```bash
# run the app
./mvnw spring-boot:run

# or build the image locally (if Docker available)
docker build -t item-list-app:dev .
docker run -p 8080:8080 -e DB_HOST=host.docker.internal -e DB_NAME=items -e DB_USER=postgres -e DB_PASSWORD=postgres item-list-app:dev
```

Open `http://localhost:8080` to view the responsive list.

---

### Roadmap / Next Steps
1. Scaffold project structure and baseline components shown above
2. Add authentication/authorization (Azure AD) if required
3. Add pagination controls and filtering in UI
4. Implement real batch readers (DB, Azure Blob) and processors
5. Introduce Flyway/Liquibase migrations and production DB
6. Harden container (non-root, slim base) and add SBOM/scanning
7. Wire CI/CD to ACR and ACA with approvals

---

### Appendix: Sample Data
```
# src/main/resources/items.csv
name,status
Widget A,NEW
Widget B,PROCESSED
Widget C,FAILED
```

