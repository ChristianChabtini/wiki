# List View Application

A modern web application featuring a responsive list view interface, built with Java Spring Boot backend (including Spring Batch) and deployed as an Azure container.

## 🚀 Features

- **Responsive List View Interface**: Mobile-first design with Bootstrap 5
- **REST API**: Full CRUD operations with pagination, sorting, and filtering
- **Spring Batch Processing**: Scheduled jobs for data processing
- **PostgreSQL Database**: Robust data persistence
- **Docker Containerization**: Easy deployment and scaling
- **Azure Cloud Ready**: Optimized for Azure Container Instances
- **Health Monitoring**: Built-in health checks and metrics

## 🏗️ Architecture

```
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│   Frontend      │    │   Backend       │    │   Database      │
│   (Responsive)  │◄──►│   Spring Boot   │◄──►│   PostgreSQL    │
│                 │    │   + Batch       │    │                 │
└─────────────────┘    └─────────────────┘    └─────────────────┘
         │                       │                       │
         └───────────────────────┼───────────────────────┘
                                 │
                    ┌─────────────────┐
                    │   Azure Cloud   │
                    │   Container     │
                    └─────────────────┘
```

## 🛠️ Technology Stack

### Backend
- **Java 17**
- **Spring Boot 3.x**
- **Spring Batch 5.x**
- **Spring Data JPA**
- **PostgreSQL**
- **Maven**

### Frontend
- **HTML5 / CSS3**
- **JavaScript ES6+**
- **Bootstrap 5**
- **Responsive Design**

### DevOps
- **Docker**
- **Azure Container Registry**
- **Azure Container Instances**
- **GitHub Actions CI/CD**

## 🚀 Quick Start

### Prerequisites

- Java 17+
- Docker & Docker Compose
- Maven 3.6+
- (Optional) Azure CLI for cloud deployment

### Local Development

1. **Clone the repository**
   ```bash
   git clone <repository-url>
   cd listview-app
   ```

2. **Start with Docker Compose**
   ```bash
   docker-compose up -d
   ```

3. **Access the application**
   - Application: http://localhost:8080
   - API: http://localhost:8080/api/items
   - Health Check: http://localhost:8080/actuator/health

### Manual Setup

1. **Start PostgreSQL**
   ```bash
   docker run -d --name postgres \
     -e POSTGRES_DB=listviewdb \
     -e POSTGRES_USER=listview_user \
     -e POSTGRES_PASSWORD=listview_pass \
     -p 5432:5432 postgres:15-alpine
   ```

2. **Build and run the application**
   ```bash
   ./mvnw clean package
   java -jar target/listview-app-1.0.0.jar
   ```

## 📖 API Documentation

### Items API

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/items` | Get paginated list of items |
| GET | `/api/items/{id}` | Get specific item |
| POST | `/api/items` | Create new item |
| PUT | `/api/items/{id}` | Update item |
| DELETE | `/api/items/{id}` | Delete item |
| GET | `/api/items/search` | Search with filters |
| GET | `/api/items/stats` | Get statistics |

### Batch API

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/batch/jobs/start` | Start batch job |
| GET | `/api/batch/jobs/{id}/status` | Get job status |

### Query Parameters

**Pagination & Sorting:**
- `page`: Page number (0-based)
- `size`: Items per page (default: 10)
- `sort`: Sort field (id, name, status, createdDate, updatedDate)
- `direction`: Sort direction (asc, desc)

**Filtering:**
- `name`: Filter by name (partial match)
- `description`: Filter by description (partial match)
- `status`: Filter by status (ACTIVE, PENDING, COMPLETED, INACTIVE, ARCHIVED)
- `startDate`: Filter by creation date (from)
- `endDate`: Filter by creation date (to)

### Example Requests

**Get items with pagination:**
```bash
curl "http://localhost:8080/api/items?page=0&size=10&sort=name&direction=asc"
```

**Search items:**
```bash
curl "http://localhost:8080/api/items/search?name=sample&status=ACTIVE"
```

**Create item:**
```bash
curl -X POST "http://localhost:8080/api/items" \
  -H "Content-Type: application/json" \
  -d '{"name":"New Item","description":"Description","status":"ACTIVE"}'
```

## 🏭 Batch Processing

The application includes Spring Batch jobs for:
- Data validation and cleanup
- Status updates based on business rules
- Archive old items
- Generate reports

**Start a batch job:**
```bash
curl -X POST "http://localhost:8080/api/batch/jobs/start"
```

## 🐳 Docker Deployment

### Build Image

```bash
docker build -t listview-app .
```

### Run with Docker Compose

```bash
docker-compose up -d
```

### Environment Variables

| Variable | Description | Default |
|----------|-------------|---------|
| `SPRING_PROFILES_ACTIVE` | Active profile | `docker` |
| `DB_USERNAME` | Database username | `listview_user` |
| `DB_PASSWORD` | Database password | `listview_pass` |
| `SPRING_DATASOURCE_URL` | Database URL | `jdbc:postgresql://postgres:5432/listviewdb` |

## ☁️ Azure Deployment

### Automated Deployment

1. **Run deployment script:**
   ```bash
   cd azure
   ./deploy.sh
   ```

2. **Follow the prompts** for Azure login and configuration

### Manual Azure Deployment

1. **Login to Azure**
   ```bash
   az login
   ```

2. **Create Resource Group**
   ```bash
   az group create --name listview-app-rg --location eastus
   ```

3. **Create Container Registry**
   ```bash
   az acr create --resource-group listview-app-rg --name listviewregistry --sku Basic
   ```

4. **Build and Push Image**
   ```bash
   az acr build --registry listviewregistry --image listview-app:latest .
   ```

5. **Deploy to Container Instances**
   ```bash
   az container create \
     --resource-group listview-app-rg \
     --name listview-app-container \
     --image listviewregistry.azurecr.io/listview-app:latest \
     --dns-name-label listview-app-unique \
     --ports 8080
   ```

### CI/CD with GitHub Actions

The repository includes a GitHub Actions workflow for automated deployment:

1. **Set up secrets** in your GitHub repository:
   - `AZURE_CREDENTIALS`: Azure service principal credentials
   - `DB_USERNAME`: Database username
   - `DB_PASSWORD`: Database password
   - `DB_CONNECTION_STRING`: Full database connection string

2. **Push to main branch** to trigger deployment

## 🖥️ Frontend Features

### Responsive Design
- Mobile-first approach
- Bootstrap 5 components
- Dark mode support
- Touch-friendly interface

### User Interface
- **List View**: Paginated table with sorting
- **Search & Filter**: Advanced filtering options
- **CRUD Operations**: Add, edit, delete items
- **Statistics Dashboard**: Real-time metrics
- **Batch Job Management**: Start and monitor jobs

### Browser Support
- Chrome 90+
- Firefox 88+
- Safari 14+
- Edge 90+

## 🔧 Configuration

### Application Properties

Key configuration options in `application.yml`:

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/listviewdb
    username: listview_user
    password: listview_pass
  
  batch:
    job:
      enabled: false  # Disable auto-start
    
server:
  port: 8080

app:
  batch:
    chunk-size: 10
    thread-pool-size: 5
```

### Environment-Specific Profiles

- `application.yml`: Default configuration
- `application-docker.yml`: Docker container settings
- `application-azure.yml`: Azure cloud settings

## 📊 Monitoring & Health Checks

### Health Endpoints

- `/actuator/health`: Application health status
- `/actuator/health/liveness`: Kubernetes liveness probe
- `/actuator/health/readiness`: Kubernetes readiness probe
- `/actuator/metrics`: Application metrics
- `/actuator/info`: Application information

### Logging

Structured logging with configurable levels:
- Application logs: `/var/log/listview-app.log`
- Console output with timestamp and thread info
- Different log levels for different environments

## 🧪 Testing

### Run Tests

```bash
./mvnw test
```

### Integration Tests

```bash
./mvnw verify
```

### Test Coverage

Generate coverage report:
```bash
./mvnw jacoco:report
```

## 🚨 Troubleshooting

### Common Issues

**Application won't start:**
- Check database connection
- Verify Java version (17+)
- Check port 8080 availability

**Database connection errors:**
- Verify PostgreSQL is running
- Check credentials and connection string
- Ensure database exists

**Docker issues:**
- Check Docker daemon is running
- Verify image build completed successfully
- Check container logs: `docker logs <container-name>`

### Getting Help

1. Check application logs
2. Verify health endpoints
3. Check database connectivity
4. Review Docker container status

## 📝 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## 🤝 Contributing

1. Fork the repository
2. Create a feature branch
3. Commit your changes
4. Push to the branch
5. Create a Pull Request

## 📞 Support

For support and questions:
- Create an issue in the repository
- Check the documentation
- Review the troubleshooting guide

---

**Built with ❤️ using Spring Boot and modern web technologies**