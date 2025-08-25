#!/bin/bash

# Azure Deployment Script for List View Application

set -e

# Configuration
RESOURCE_GROUP="listview-app-rg"
LOCATION="eastus"
ACR_NAME="listviewregistry"
ACI_NAME="listview-app-container"
APP_NAME="listview-app"
DB_SERVER_NAME="listview-postgres-server"
STORAGE_ACCOUNT="listviewstorage"

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

echo_info() {
    echo -e "${GREEN}[INFO]${NC} $1"
}

echo_warn() {
    echo -e "${YELLOW}[WARN]${NC} $1"
}

echo_error() {
    echo -e "${RED}[ERROR]${NC} $1"
}

# Check if Azure CLI is installed
if ! command -v az &> /dev/null; then
    echo_error "Azure CLI is not installed. Please install it first."
    exit 1
fi

# Login to Azure (if not already logged in)
echo_info "Checking Azure login status..."
if ! az account show &> /dev/null; then
    echo_info "Logging in to Azure..."
    az login
fi

# Create Resource Group
echo_info "Creating resource group: $RESOURCE_GROUP"
az group create --name $RESOURCE_GROUP --location $LOCATION

# Create Azure Container Registry
echo_info "Creating Azure Container Registry: $ACR_NAME"
az acr create --resource-group $RESOURCE_GROUP --name $ACR_NAME --sku Basic --admin-enabled true

# Get ACR login server
ACR_LOGIN_SERVER=$(az acr show --name $ACR_NAME --resource-group $RESOURCE_GROUP --query "loginServer" --output tsv)
echo_info "ACR Login Server: $ACR_LOGIN_SERVER"

# Build and push Docker image
echo_info "Building and pushing Docker image..."
cd ..
az acr build --registry $ACR_NAME --image $APP_NAME:latest .
cd azure

# Create PostgreSQL server
echo_info "Creating PostgreSQL server: $DB_SERVER_NAME"
az postgres server create \
    --resource-group $RESOURCE_GROUP \
    --name $DB_SERVER_NAME \
    --location $LOCATION \
    --admin-user listview_admin \
    --admin-password "SecurePassword123!" \
    --sku-name GP_Gen5_2 \
    --version 13

# Configure PostgreSQL firewall
echo_info "Configuring PostgreSQL firewall rules..."
az postgres server firewall-rule create \
    --resource-group $RESOURCE_GROUP \
    --server $DB_SERVER_NAME \
    --name "AllowAzureServices" \
    --start-ip-address 0.0.0.0 \
    --end-ip-address 0.0.0.0

# Create PostgreSQL database
echo_info "Creating database..."
az postgres db create \
    --resource-group $RESOURCE_GROUP \
    --server-name $DB_SERVER_NAME \
    --name listviewdb

# Create Storage Account for persistent volumes
echo_info "Creating storage account: $STORAGE_ACCOUNT"
az storage account create \
    --resource-group $RESOURCE_GROUP \
    --name $STORAGE_ACCOUNT \
    --location $LOCATION \
    --sku Standard_LRS

# Get storage account key
STORAGE_KEY=$(az storage account keys list --resource-group $RESOURCE_GROUP --account-name $STORAGE_ACCOUNT --query "[0].value" --output tsv)

# Create file share for PostgreSQL data
echo_info "Creating file share for PostgreSQL data..."
az storage share create \
    --name postgres-data \
    --account-name $STORAGE_ACCOUNT \
    --account-key $STORAGE_KEY

# Get ACR credentials
ACR_USERNAME=$(az acr credential show --name $ACR_NAME --query "username" --output tsv)
ACR_PASSWORD=$(az acr credential show --name $ACR_NAME --query "passwords[0].value" --output tsv)

# Deploy to Azure Container Instances
echo_info "Deploying to Azure Container Instances..."
az container create \
    --resource-group $RESOURCE_GROUP \
    --name $ACI_NAME \
    --image $ACR_LOGIN_SERVER/$APP_NAME:latest \
    --registry-login-server $ACR_LOGIN_SERVER \
    --registry-username $ACR_USERNAME \
    --registry-password $ACR_PASSWORD \
    --dns-name-label listview-app-$(date +%s) \
    --ports 8080 \
    --environment-variables \
        SPRING_PROFILES_ACTIVE=azure \
        SPRING_DATASOURCE_URL="jdbc:postgresql://$DB_SERVER_NAME.postgres.database.azure.com:5432/listviewdb" \
        DB_USERNAME=listview_admin@$DB_SERVER_NAME \
        DB_PASSWORD="SecurePassword123!" \
    --cpu 2 \
    --memory 4

# Get container instance details
echo_info "Getting container instance details..."
FQDN=$(az container show --resource-group $RESOURCE_GROUP --name $ACI_NAME --query "ipAddress.fqdn" --output tsv)
IP=$(az container show --resource-group $RESOURCE_GROUP --name $ACI_NAME --query "ipAddress.ip" --output tsv)

echo_info "Deployment completed successfully!"
echo_info "Application URL: http://$FQDN:8080"
echo_info "Public IP: $IP"
echo_info "Health Check: http://$FQDN:8080/actuator/health"

# Create deployment summary
cat > deployment-summary.txt << EOF
Azure Deployment Summary
========================

Resource Group: $RESOURCE_GROUP
Location: $LOCATION

Resources Created:
- Container Registry: $ACR_NAME
- Container Instance: $ACI_NAME
- PostgreSQL Server: $DB_SERVER_NAME
- Storage Account: $STORAGE_ACCOUNT

Application Details:
- URL: http://$FQDN:8080
- IP Address: $IP
- Health Check: http://$FQDN:8080/actuator/health

Database Details:
- Server: $DB_SERVER_NAME.postgres.database.azure.com
- Database: listviewdb
- Username: listview_admin@$DB_SERVER_NAME

Next Steps:
1. Access the application at the URL above
2. Monitor logs: az container logs --resource-group $RESOURCE_GROUP --name $ACI_NAME
3. Scale if needed: az container create with different CPU/memory settings
4. Set up monitoring and alerts in Azure Portal

EOF

echo_info "Deployment summary saved to deployment-summary.txt"