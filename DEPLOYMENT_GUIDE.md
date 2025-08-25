# Deployment Guide

This guide provides step-by-step instructions for deploying the List View Application in various environments.

## 📋 Prerequisites

Before deploying, ensure you have:

- ✅ Java 17 or later
- ✅ Docker and Docker Compose
- ✅ Azure CLI (for Azure deployment)
- ✅ Git
- ✅ Maven 3.6+

## 🏠 Local Development Deployment

### Option 1: Docker Compose (Recommended)

1. **Clone the repository**
   ```bash
   git clone <repository-url>
   cd listview-app
   ```

2. **Start all services**
   ```bash
   docker-compose up -d
   ```

3. **Verify deployment**
   ```bash
   # Check container status
   docker-compose ps
   
   # Check application health
   curl http://localhost:8080/actuator/health
   ```

4. **Access the application**
   - Web Interface: http://localhost:8080
   - API Documentation: http://localhost:8080/api/items
   - Health Dashboard: http://localhost:8080/actuator/health

### Option 2: Manual Setup

1. **Start PostgreSQL**
   ```bash
   docker run -d --name listview-postgres \
     -e POSTGRES_DB=listviewdb \
     -e POSTGRES_USER=listview_user \
     -e POSTGRES_PASSWORD=listview_pass \
     -p 5432:5432 \
     postgres:15-alpine
   ```

2. **Build the application**
   ```bash
   ./mvnw clean package -DskipTests
   ```

3. **Run the application**
   ```bash
   java -jar target/listview-app-1.0.0.jar
   ```

4. **Verify deployment**
   ```bash
   curl http://localhost:8080/actuator/health
   ```

## ☁️ Azure Cloud Deployment

### Option 1: Automated Script (Recommended)

1. **Login to Azure**
   ```bash
   az login
   ```

2. **Run deployment script**
   ```bash
   cd azure
   chmod +x deploy.sh
   ./deploy.sh
   ```

3. **Follow the prompts** and wait for completion

4. **Access your application**
   The script will output the application URL at the end.

### Option 2: Manual Azure Deployment

#### Step 1: Create Azure Resources

1. **Create Resource Group**
   ```bash
   az group create \
     --name listview-app-rg \
     --location eastus
   ```

2. **Create Container Registry**
   ```bash
   az acr create \
     --resource-group listview-app-rg \
     --name listviewregistry \
     --sku Basic \
     --admin-enabled true
   ```

3. **Create PostgreSQL Server**
   ```bash
   az postgres server create \
     --resource-group listview-app-rg \
     --name listview-postgres-server \
     --location eastus \
     --admin-user listview_admin \
     --admin-password "SecurePassword123!" \
     --sku-name GP_Gen5_2 \
     --version 13
   ```

4. **Configure PostgreSQL Firewall**
   ```bash
   az postgres server firewall-rule create \
     --resource-group listview-app-rg \
     --server listview-postgres-server \
     --name "AllowAzureServices" \
     --start-ip-address 0.0.0.0 \
     --end-ip-address 0.0.0.0
   ```

5. **Create Database**
   ```bash
   az postgres db create \
     --resource-group listview-app-rg \
     --server-name listview-postgres-server \
     --name listviewdb
   ```

#### Step 2: Build and Push Docker Image

1. **Build and push to ACR**
   ```bash
   az acr build \
     --registry listviewregistry \
     --image listview-app:latest \
     .
   ```

#### Step 3: Deploy Container Instance

1. **Get ACR credentials**
   ```bash
   ACR_LOGIN_SERVER=$(az acr show --name listviewregistry --resource-group listview-app-rg --query "loginServer" --output tsv)
   ACR_USERNAME=$(az acr credential show --name listviewregistry --query "username" --output tsv)
   ACR_PASSWORD=$(az acr credential show --name listviewregistry --query "passwords[0].value" --output tsv)
   ```

2. **Create container instance**
   ```bash
   az container create \
     --resource-group listview-app-rg \
     --name listview-app-container \
     --image $ACR_LOGIN_SERVER/listview-app:latest \
     --registry-login-server $ACR_LOGIN_SERVER \
     --registry-username $ACR_USERNAME \
     --registry-password $ACR_PASSWORD \
     --dns-name-label listview-app-$(date +%s) \
     --ports 8080 \
     --environment-variables \
       SPRING_PROFILES_ACTIVE=azure \
       SPRING_DATASOURCE_URL="jdbc:postgresql://listview-postgres-server.postgres.database.azure.com:5432/listviewdb" \
       DB_USERNAME=listview_admin@listview-postgres-server \
       DB_PASSWORD="SecurePassword123!" \
     --cpu 2 \
     --memory 4
   ```

3. **Get application URL**
   ```bash
   az container show \
     --resource-group listview-app-rg \
     --name listview-app-container \
     --query "ipAddress.fqdn" \
     --output tsv
   ```

## 🔄 CI/CD Deployment with GitHub Actions

### Setup GitHub Actions

1. **Create Azure Service Principal**
   ```bash
   az ad sp create-for-rbac \
     --name "listview-app-sp" \
     --role contributor \
     --scopes /subscriptions/YOUR_SUBSCRIPTION_ID/resourceGroups/listview-app-rg \
     --sdk-auth
   ```

2. **Add GitHub Secrets**
   
   Go to your repository Settings > Secrets and add:
   
   - `AZURE_CREDENTIALS`: The JSON output from the service principal creation
   - `DB_USERNAME`: Database username
   - `DB_PASSWORD`: Database password
   - `DB_CONNECTION_STRING`: Full PostgreSQL connection string

3. **Trigger Deployment**
   ```bash
   git push origin main
   ```

### Workflow Features

- ✅ Automated testing
- ✅ Docker image building
- ✅ Azure deployment
- ✅ Health checks
- ✅ Rollback on failure

## 🔧 Configuration Management

### Environment Variables

| Variable | Development | Docker | Azure |
|----------|------------|--------|-------|
| `SPRING_PROFILES_ACTIVE` | `dev` | `docker` | `azure` |
| `DB_USERNAME` | `listview_user` | `listview_user` | `listview_admin@server` |
| `DB_PASSWORD` | `listview_pass` | `listview_pass` | `SecurePassword123!` |
| `SPRING_DATASOURCE_URL` | `localhost:5432` | `postgres:5432` | `azure-server:5432` |

### Profile-Specific Configuration

**Local Development (`application.yml`)**
```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/listviewdb
  jpa:
    hibernate:
      ddl-auto: create-drop
    show-sql: true
```

**Docker (`application-docker.yml`)**
```yaml
spring:
  datasource:
    url: jdbc:postgresql://postgres:5432/listviewdb
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: false
```

**Azure (`application-azure.yml`)**
```yaml
spring:
  datasource:
    url: ${SPRING_DATASOURCE_URL}
  jpa:
    hibernate:
      ddl-auto: validate
    show-sql: false
```

## 📊 Post-Deployment Verification

### Health Checks

1. **Application Health**
   ```bash
   curl http://your-app-url/actuator/health
   ```

2. **Database Connectivity**
   ```bash
   curl http://your-app-url/api/items/stats
   ```

3. **API Functionality**
   ```bash
   # Get items
   curl http://your-app-url/api/items
   
   # Create item
   curl -X POST http://your-app-url/api/items \
     -H "Content-Type: application/json" \
     -d '{"name":"Test Item","status":"ACTIVE"}'
   ```

### Performance Testing

1. **Load Testing**
   ```bash
   # Using Apache Bench
   ab -n 1000 -c 10 http://your-app-url/api/items
   
   # Using curl for basic testing
   for i in {1..100}; do
     curl -s http://your-app-url/api/items > /dev/null
     echo "Request $i completed"
   done
   ```

2. **Memory and CPU Monitoring**
   ```bash
   # Docker stats
   docker stats listview-app
   
   # Azure Container Instance metrics
   az monitor metrics list \
     --resource /subscriptions/YOUR_SUBSCRIPTION/resourceGroups/listview-app-rg/providers/Microsoft.ContainerInstance/containerGroups/listview-app-container \
     --metric-names "CpuUsage,MemoryUsage"
   ```

## 🚨 Troubleshooting

### Common Deployment Issues

#### Issue: Container fails to start
```bash
# Check container logs
docker logs listview-app-container

# Common solutions:
# 1. Verify database connection
# 2. Check environment variables
# 3. Ensure port 8080 is available
```

#### Issue: Database connection failure
```bash
# Test database connectivity
docker exec -it listview-postgres psql -U listview_user -d listviewdb -c "SELECT 1;"

# Azure PostgreSQL test
psql "host=listview-postgres-server.postgres.database.azure.com port=5432 dbname=listviewdb user=listview_admin@listview-postgres-server sslmode=require"
```

#### Issue: Application health check fails
```bash
# Check application logs
kubectl logs deployment/listview-app  # For Kubernetes
docker logs listview-app              # For Docker

# Verify endpoints
curl -v http://localhost:8080/actuator/health
```

### Performance Issues

#### High Memory Usage
```bash
# Check Java heap settings
docker exec listview-app-container java -XX:+PrintFlagsFinal -version | grep HeapSize

# Adjust memory in docker-compose.yml
environment:
  - JAVA_OPTS=-Xmx1g -Xms512m
```

#### Slow Database Queries
```bash
# Enable SQL logging
SPRING_JPA_SHOW_SQL=true

# Check database indexes
psql -d listviewdb -c "SELECT * FROM pg_stat_user_indexes;"
```

## 🔄 Updates and Maintenance

### Rolling Updates

1. **Build new image**
   ```bash
   docker build -t listview-app:v2.0 .
   ```

2. **Update deployment**
   ```bash
   # Docker Compose
   docker-compose up -d --no-deps app
   
   # Azure Container Instance
   az container create --resource-group listview-app-rg --name listview-app-container-v2 ...
   ```

### Database Migrations

1. **Backup database**
   ```bash
   pg_dump -h hostname -U username -d listviewdb > backup.sql
   ```

2. **Apply migrations**
   ```bash
   # Flyway migrations (if implemented)
   ./mvnw flyway:migrate
   ```

### Monitoring and Alerts

1. **Set up Azure Monitor**
   ```bash
   az monitor action-group create \
     --resource-group listview-app-rg \
     --name listview-alerts \
     --short-name alerts
   ```

2. **Configure log analytics**
   ```bash
   az monitor log-analytics workspace create \
     --resource-group listview-app-rg \
     --workspace-name listview-logs
   ```

## 📚 Additional Resources

- [Spring Boot Documentation](https://spring.io/projects/spring-boot)
- [Docker Documentation](https://docs.docker.com/)
- [Azure Container Instances](https://docs.microsoft.com/en-us/azure/container-instances/)
- [GitHub Actions](https://docs.github.com/en/actions)

## 🆘 Support

If you encounter issues during deployment:

1. Check the application logs
2. Verify all prerequisites are met
3. Ensure environment variables are set correctly
4. Test database connectivity separately
5. Review the troubleshooting section above

For additional support, please create an issue in the repository with:
- Deployment environment details
- Error messages and logs
- Steps to reproduce the issue

---

**Happy Deploying! 🚀**