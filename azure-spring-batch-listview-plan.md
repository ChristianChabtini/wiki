## Azure-deployed Spring Batch List View Web App — Architecture and Implementation Plan

### 1) Goals and Scope
- **Goal**: Build a containerized Java web application with a responsive list-view UI, a Spring Boot backend using Spring Batch for offline/bulk processing, and deploy it to Azure.
- **Scope**:
  - Server-side web UI (responsive list view) rendered by Spring MVC + Thymeleaf
  - REST endpoints for list data and batch job operations
  - Spring Batch job for ingesting/transforming data (e.g., CSV to database)
  - Containerized build and deploy to Azure Container Apps or Azure Container Instances
  - CI-ready with repeatable commands and infra references

### 2) High-Level Architecture
- **Client**: Browser renders a responsive list view (Bootstrap + Thymeleaf) and can call REST endpoints for pagination/sorting. Optional front-end interactivity via small JS snippets.
- **Web/API**: Spring Boot (Web MVC, Spring Data, Spring Validation, Actuator). Serves server-side pages and JSON endpoints.
- **Batch**: Spring Batch job(s) for ingestion and processing; Job Launcher exposed via REST and/or scheduled.
- **Data**: Relational database (Local: H2; Azure: Azure Database for PostgreSQL or Azure SQL). Spring Data JPA for persistence.
- **Observability**: Spring Boot Actuator, structured logs, optional OpenTelemetry.
- **Containerization**: Multi-stage Dockerfile; image pushed to Azure Container Registry (ACR).
- **Deployment**: Azure Container Apps (recommended) or Azure Container Instances (simpler) with environment variables and secrets.

#### Logical Diagram (textual)
Browser ⇄ Spring MVC Controllers ⇄ Service Layer ⇄ Repository ⇄ Database
                             ↘ Spring Batch Jobs (reader → processor → writer)

### 3) Technology Stack
- **Java**: 17+
- **Spring Boot**: 3.x (Web, Thymeleaf, Data JPA, Validation, Batch, Actuator)
- **DB**: H2 (local dev), Azure PostgreSQL (prod) or Azure SQL
- **Build**: Maven
- **UI**: Thymeleaf templates + Bootstrap 5
- **Container**: Docker, ACR
- **Azure Runtime**: Azure Container Apps (ACA) or Azure Container Instances (ACI)

### 4) Project Structure
```
spring-batch-listview/
  ├─ pom.xml
  ├─ src/main/java/com/example/listview/
  │   ├─ AppApplication.java
  │   ├─ config/
  │   │   └─ BatchConfig.java
  │   ├─ controller/
  │   │   ├─ ItemController.java
  │   │   └─ JobLauncherController.java
  │   ├─ domain/
  │   │   └─ Item.java
  │   ├─ repo/
  │   │   └─ ItemRepository.java
  │   └─ service/
  │       └─ ItemService.java
  ├─ src/main/resources/
  │   ├─ application.yml
  │   ├─ templates/items/list.html
  │   └─ data/items.csv (example input)
  └─ Dockerfile
```

### 5) API and UI Design
- **Pages**:
  - GET `/items` — server-rendered responsive list view
- **REST**:
  - GET `/api/items?page={n}&size={m}&sort=createdAt,desc` — JSON list with pagination
  - POST `/api/batch/jobs/import` — start import job
  - GET `/api/batch/jobs/{executionId}` — get job execution status
  - GET `/actuator/health` — health endpoint

### 6) Core Domain Model
```java
package com.example.listview.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "items")
public class Item {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String status;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setName(String name) { this.name = name; }
    public void setStatus(String status) { this.status = status; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
```

```java
package com.example.listview.repo;

import com.example.listview.domain.Item;
import org.springframework.data.repository.PagingAndSortingRepository;

public interface ItemRepository extends PagingAndSortingRepository<Item, Long> {}
```

### 7) Service and Controllers
```java
package com.example.listview.service;

import com.example.listview.domain.Item;
import com.example.listview.repo.ItemRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
public class ItemService {
    private final ItemRepository itemRepository;
    public ItemService(ItemRepository itemRepository) { this.itemRepository = itemRepository; }

    public Page<Item> listItems(int page, int size, String sort) {
        Sort s = Sort.by(sort == null ? "createdAt" : sort).descending();
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(size, 100), s);
        return itemRepository.findAll(pageable);
    }
}
```

```java
package com.example.listview.controller;

import com.example.listview.service.ItemService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class ItemController {
    private final ItemService itemService;
    public ItemController(ItemService itemService) { this.itemService = itemService; }

    @GetMapping("/items")
    public String list(@RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "20") int size,
                       Model model) {
        model.addAttribute("items", itemService.listItems(page, size, "createdAt"));
        model.addAttribute("page", page);
        model.addAttribute("size", size);
        return "items/list";
    }
}
```

```java
package com.example.listview.controller;

import com.example.listview.service.ItemService;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.example.listview.domain.Item;

@RestController
@RequestMapping("/api/items")
public class ItemApiController {
    private final ItemService itemService;
    public ItemApiController(ItemService itemService) { this.itemService = itemService; }

    @GetMapping
    public Page<Item> list(@RequestParam(defaultValue = "0") int page,
                           @RequestParam(defaultValue = "20") int size,
                           @RequestParam(required = false) String sort) {
        return itemService.listItems(page, size, sort);
    }
}
```

### 8) Spring Batch Configuration and Job Launcher
```java
package com.example.listview.config;

import com.example.listview.domain.Item;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.EnableBatchProcessing;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.batch.item.database.JpaItemWriter;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.batch.item.file.mapping.BeanWrapperFieldSetMapper;
import org.springframework.batch.item.file.separator.DefaultRecordSeparatorPolicy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.transaction.PlatformTransactionManager;

import jakarta.persistence.EntityManagerFactory;

@Configuration
@EnableBatchProcessing
public class BatchConfig {

    @Bean
    public FlatFileItemReader<Item> itemReader(@Value("${app.batch.input-file:data/items.csv}") String inputFile) {
        return new FlatFileItemReaderBuilder<Item>()
                .name("itemReader")
                .resource(new ClassPathResource(inputFile))
                .linesToSkip(1)
                .recordSeparatorPolicy(new DefaultRecordSeparatorPolicy())
                .delimited()
                .names("name", "status")
                .fieldSetMapper(new BeanWrapperFieldSetMapper<>() {{ setTargetType(Item.class); }})
                .build();
    }

    @Bean
    public ItemProcessor<Item, Item> itemProcessor() {
        return item -> {
            item.setName(item.getName().trim());
            item.setStatus(item.getStatus().toUpperCase());
            return item;
        };
    }

    @Bean
    public JpaItemWriter<Item> itemWriter(EntityManagerFactory entityManagerFactory) {
        JpaItemWriter<Item> writer = new JpaItemWriter<>();
        writer.setEntityManagerFactory(entityManagerFactory);
        return writer;
    }

    @Bean
    public Step importStep(JobRepository jobRepository,
                           PlatformTransactionManager transactionManager,
                           FlatFileItemReader<Item> reader,
                           ItemProcessor<Item, Item> processor,
                           JpaItemWriter<Item> writer) {
        return new StepBuilder("importStep", jobRepository)
                .<Item, Item>chunk(100, transactionManager)
                .reader(reader)
                .processor(processor)
                .writer(writer)
                .build();
    }

    @Bean
    public Job importJob(JobRepository jobRepository, Step importStep) {
        return new JobBuilder("importJob", jobRepository)
                .incrementer(new RunIdIncrementer())
                .start(importStep)
                .build();
    }
}
```

```java
package com.example.listview.controller;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.explore.JobExplorer;
import org.springframework.batch.core.JobExecution;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/batch/jobs")
public class JobLauncherController {
    private final Job importJob;
    private final JobLauncher jobLauncher;
    private final JobExplorer jobExplorer;

    public JobLauncherController(Job importJob, JobLauncher jobLauncher, JobExplorer jobExplorer) {
        this.importJob = importJob;
        this.jobLauncher = jobLauncher;
        this.jobExplorer = jobExplorer;
    }

    @PostMapping("/import")
    public String launchImport() throws Exception {
        JobParameters params = new JobParametersBuilder()
                .addLong("timestamp", System.currentTimeMillis())
                .toJobParameters();
        JobExecution execution = jobLauncher.run(importJob, params);
        return String.valueOf(execution.getId());
    }

    @GetMapping("/{executionId}")
    public String status(@PathVariable Long executionId) {
        JobExecution exec = jobExplorer.getJobExecution(executionId);
        return exec == null ? "NOT_FOUND" : exec.getStatus().toString();
    }
}
```

### 9) Thymeleaf Responsive List View
```html
<!DOCTYPE html>
<html xmlns:th="http://www.thymeleaf.org">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>Items</title>
  <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet" />
  <style> body { padding: 1rem; } </style>
  <meta name="color-scheme" content="light dark" />
  <style>@media (prefers-color-scheme: dark) { body { background: #121212; color: #eaeaea; } .table { color: inherit; } }</style>
  </head>
<body>
  <div class="container">
    <h1 class="my-3">Items</h1>
    <div class="table-responsive">
      <table class="table table-striped table-hover align-middle">
        <thead>
          <tr>
            <th>ID</th>
            <th>Name</th>
            <th>Status</th>
            <th>Created</th>
          </tr>
        </thead>
        <tbody>
          <tr th:each="item : ${items}">
            <td th:text="${item.id}"></td>
            <td th:text="${item.name}"></td>
            <td th:text="${item.status}"></td>
            <td th:text="${#temporals.format(item.createdAt, 'yyyy-MM-dd HH:mm')}"></td>
          </tr>
        </tbody>
      </table>
    </div>

    <nav>
      <ul class="pagination">
        <li class="page-item" th:classappend="${page == 0} ? 'disabled'">
          <a class="page-link" th:href="@{'/items'(page=${page-1}, size=${size})}">Previous</a>
        </li>
        <li class="page-item">
          <a class="page-link" th:href="@{'/items'(page=${page+1}, size=${size})}">Next</a>
        </li>
      </ul>
    </nav>
  </div>
  <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
  </body>
</html>
```

### 10) Configuration and Build Files
```xml
<!-- pom.xml (relevant parts) -->
<project xmlns="http://maven.apache.org/POM/4.0.0" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
  <modelVersion>4.0.0</modelVersion>
  <groupId>com.example</groupId>
  <artifactId>spring-batch-listview</artifactId>
  <version>0.0.1-SNAPSHOT</version>
  <packaging>jar</packaging>

  <properties>
    <java.version>17</java.version>
    <spring-boot.version>3.3.3</spring-boot.version>
  </properties>

  <dependencyManagement>
    <dependencies>
      <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-dependencies</artifactId>
        <version>${spring-boot.version}</version>
        <type>pom</type>
        <scope>import</scope>
      </dependency>
    </dependencies>
  </dependencyManagement>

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
      <groupId>com.h2database</groupId>
      <artifactId>h2</artifactId>
      <scope>runtime</scope>
    </dependency>
    <dependency>
      <groupId>org.postgresql</groupId>
      <artifactId>postgresql</artifactId>
      <scope>runtime</scope>
    </dependency>
  </dependencies>

  <build>
    <plugins>
      <plugin>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-maven-plugin</artifactId>
      </plugin>
    </plugins>
  </build>
</project>
```

```yaml
# src/main/resources/application.yml
spring:
  datasource:
    url: jdbc:h2:mem:itemsdb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE
    username: sa
    password: ""
    driver-class-name: org.h2.Driver
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: false
  batch:
    jdbc:
      initialize-schema: always

management:
  endpoints:
    web:
      exposure:
        include: health,info

app:
  batch:
    input-file: data/items.csv
```

```dockerfile
# Dockerfile (multi-stage, JDK17)
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn -q -e -DskipTests dependency:go-offline
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -q -e -DskipTests package

FROM eclipse-temurin:17-jre
ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75"
WORKDIR /app
COPY --from=build /app/target/*-SNAPSHOT.jar /app/app.jar
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
```

```yaml
# Optional: Azure Container Apps manifest (azure-containerapp.yaml)
name: spring-batch-listview
type: containerapp
location: eastus
properties:
  environmentId: ${ACA_ENV_ID}
  configuration:
    ingress:
      external: true
      targetPort: 8080
    registries:
      - server: ${ACR_LOGIN_SERVER}
        username: ${ACR_USERNAME}
        passwordSecretRef: acr-pwd
    secrets:
      - name: acr-pwd
        value: ${ACR_PASSWORD}
      - name: db-url
        value: ${SPRING_DATASOURCE_URL}
      - name: db-user
        value: ${SPRING_DATASOURCE_USERNAME}
      - name: db-pass
        value: ${SPRING_DATASOURCE_PASSWORD}
  template:
    containers:
      - image: ${ACR_LOGIN_SERVER}/spring-batch-listview:latest
        name: app
        env:
          - name: SPRING_DATASOURCE_URL
            secretRef: db-url
          - name: SPRING_DATASOURCE_USERNAME
            secretRef: db-user
          - name: SPRING_DATASOURCE_PASSWORD
            secretRef: db-pass
```

```yaml
# .github/workflows/ci.yml (example)
name: CI
on:
  push:
    branches: [ main ]
jobs:
  build-and-push:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: azure/login@v2
        with:
          creds: ${{ secrets.AZURE_CREDENTIALS }}
      - name: ACR Build
        run: |
          az acr build \
            --registry ${{ secrets.ACR_NAME }} \
            --image spring-batch-listview:latest \
            .
```

### 11) Local Development
1. Java 17 and Maven installed.
2. Run: `mvn spring-boot:run`
3. App at http://localhost:8080/items, health at `/actuator/health`.
4. Place sample CSV at `src/main/resources/data/items.csv`:
```csv
name,status
Alpha,ok
Beta,error
Gamma,ok
```
5. Start import job: `POST /api/batch/jobs/import` and monitor `/api/batch/jobs/{id}`.

### 12) Azure Deployment (Container Apps)
Prereqs: Azure CLI (`az`), logged in, resource group, and ACR.

```bash
RESOURCE_GROUP=my-rg
LOCATION=eastus
ACR_NAME=myacr12345
APP_NAME=spring-batch-listview

az group create -n $RESOURCE_GROUP -l $LOCATION
az acr create -n $ACR_NAME -g $RESOURCE_GROUP --sku Basic

# Build & push image in ACR (server-side build)
az acr build -r $ACR_NAME -t $APP_NAME:latest .

# Create Container Apps env
ACA_ENV_NAME=${APP_NAME}-env
az extension add --name containerapp --upgrade
az provider register --namespace Microsoft.App
az containerapp env create -g $RESOURCE_GROUP -n $ACA_ENV_NAME -l $LOCATION

# Deploy app
ACR_LOGIN_SERVER=$(az acr show -n $ACR_NAME --query loginServer -o tsv)
az containerapp create \
  -g $RESOURCE_GROUP \
  -n $APP_NAME \
  --environment $ACA_ENV_NAME \
  --image $ACR_LOGIN_SERVER/$APP_NAME:latest \
  --ingress external --target-port 8080 \
  --registry-server $ACR_LOGIN_SERVER \
  --query properties.configuration.ingress.fqdn -o tsv
```

For a PostgreSQL-backed deployment, add environment variables and secrets for `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, and update `application.yml` or override via env.

### 13) Security, Scaling, and Observability
- **Security**: Add Azure AD or OAuth2 with Spring Security for protected endpoints. Use ACR permissions and Azure Key Vault for secrets.
- **Scaling**: Configure min/max replicas in Container Apps, autoscale based on CPU/requests. For batch-heavy workloads, consider a dedicated worker container.
- **Observability**: Enable Actuator, ship logs to Azure Log Analytics. Consider OpenTelemetry for traces.

### 14) Risks and Mitigations
- Batch jobs running in the same container as the web app can compete for resources. Mitigate via separate worker revision or a job runner container.
- Large CSV files require streaming readers and appropriate chunk sizes; tune chunk size and DB connection pool.
- Azure networking and DB firewall rules must allow the Container App outbound traffic.

### 15) Next Steps
1. Scaffold the project with Spring Initializr using dependencies above.
2. Implement domain, repository, controllers, and batch config per samples.
3. Add integration tests for the batch job.
4. Build and run locally, verify UI and job.
5. Containerize and push to ACR; deploy to Container Apps.
6. Add CI workflow and secret management.

