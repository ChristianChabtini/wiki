# API Documentation

This document provides comprehensive documentation for the List View Application REST API.

## 📋 Table of Contents

1. [Overview](#overview)
2. [Authentication](#authentication)
3. [Base URL](#base-url)
4. [Response Format](#response-format)
5. [Error Handling](#error-handling)
6. [Items API](#items-api)
7. [Batch Jobs API](#batch-jobs-api)
8. [Health Check API](#health-check-api)
9. [Code Examples](#code-examples)

## 🌟 Overview

The List View Application provides a RESTful API for managing items with full CRUD operations, advanced filtering, pagination, and batch processing capabilities.

### Features
- ✅ CRUD operations for items
- ✅ Pagination and sorting
- ✅ Advanced filtering and search
- ✅ Batch job management
- ✅ Health monitoring
- ✅ Real-time statistics

## 🔐 Authentication

Currently, the API does not require authentication. All endpoints are publicly accessible.

> **Note**: In production environments, consider implementing authentication using Spring Security with JWT tokens or OAuth2.

## 🌍 Base URL

**Local Development:**
```
http://localhost:8080/api
```

**Docker:**
```
http://localhost:8080/api
```

**Azure Deployment:**
```
http://your-app-name.region.azurecontainer.io:8080/api
```

## 📄 Response Format

All API responses follow a consistent JSON format:

### Success Response
```json
{
  "data": { ... },
  "status": "success",
  "timestamp": "2024-01-01T12:00:00Z"
}
```

### Paginated Response
```json
{
  "items": [ ... ],
  "currentPage": 0,
  "totalItems": 100,
  "totalPages": 10,
  "pageSize": 10,
  "hasNext": true,
  "hasPrevious": false
}
```

## ❌ Error Handling

### Error Response Format
```json
{
  "error": {
    "code": "ITEM_NOT_FOUND",
    "message": "Item with ID 123 not found",
    "details": "The requested item does not exist in the database"
  },
  "status": "error",
  "timestamp": "2024-01-01T12:00:00Z"
}
```

### HTTP Status Codes

| Code | Description |
|------|-------------|
| 200 | OK - Request successful |
| 201 | Created - Resource created successfully |
| 204 | No Content - Resource deleted successfully |
| 400 | Bad Request - Invalid request parameters |
| 404 | Not Found - Resource not found |
| 422 | Unprocessable Entity - Validation errors |
| 500 | Internal Server Error - Server error |

## 📦 Items API

### Data Model

```json
{
  "id": 1,
  "name": "Sample Item",
  "description": "This is a sample item description",
  "status": "ACTIVE",
  "createdDate": "2024-01-01T10:00:00Z",
  "updatedDate": "2024-01-01T12:00:00Z"
}
```

### Status Values
- `ACTIVE` - Item is active and available
- `PENDING` - Item is pending approval or processing
- `COMPLETED` - Item has been completed
- `INACTIVE` - Item is temporarily inactive
- `ARCHIVED` - Item has been archived

---

### GET /items
Get a paginated list of items.

**Parameters:**
| Parameter | Type | Default | Description |
|-----------|------|---------|-------------|
| `page` | integer | 0 | Page number (0-based) |
| `size` | integer | 10 | Items per page (max 100) |
| `sort` | string | id | Sort field (id, name, status, createdDate, updatedDate) |
| `direction` | string | asc | Sort direction (asc, desc) |

**Example Request:**
```bash
GET /api/items?page=0&size=10&sort=name&direction=asc
```

**Example Response:**
```json
{
  "items": [
    {
      "id": 1,
      "name": "First Item",
      "description": "Description of first item",
      "status": "ACTIVE",
      "createdDate": "2024-01-01T10:00:00Z",
      "updatedDate": "2024-01-01T10:00:00Z"
    }
  ],
  "currentPage": 0,
  "totalItems": 1,
  "totalPages": 1,
  "pageSize": 10,
  "hasNext": false,
  "hasPrevious": false
}
```

---

### GET /items/{id}
Get a specific item by ID.

**Parameters:**
| Parameter | Type | Required | Description |
|-----------|------|----------|-------------|
| `id` | integer | Yes | Item ID |

**Example Request:**
```bash
GET /api/items/1
```

**Example Response:**
```json
{
  "id": 1,
  "name": "Sample Item",
  "description": "This is a sample item",
  "status": "ACTIVE",
  "createdDate": "2024-01-01T10:00:00Z",
  "updatedDate": "2024-01-01T10:00:00Z"
}
```

**Error Response (404):**
```json
{
  "error": {
    "code": "ITEM_NOT_FOUND",
    "message": "Item with ID 999 not found"
  },
  "status": "error",
  "timestamp": "2024-01-01T12:00:00Z"
}
```

---

### POST /items
Create a new item.

**Request Body:**
```json
{
  "name": "New Item",
  "description": "Description of the new item",
  "status": "ACTIVE"
}
```

**Validation Rules:**
- `name`: Required, max 255 characters
- `description`: Optional, max 1000 characters
- `status`: Optional, defaults to ACTIVE

**Example Request:**
```bash
POST /api/items
Content-Type: application/json

{
  "name": "New Task",
  "description": "This is a new task to complete",
  "status": "PENDING"
}
```

**Example Response (201):**
```json
{
  "id": 123,
  "name": "New Task",
  "description": "This is a new task to complete",
  "status": "PENDING",
  "createdDate": "2024-01-01T12:00:00Z",
  "updatedDate": "2024-01-01T12:00:00Z"
}
```

**Validation Error Response (422):**
```json
{
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "Validation failed",
    "details": {
      "name": "Name is required"
    }
  },
  "status": "error",
  "timestamp": "2024-01-01T12:00:00Z"
}
```

---

### PUT /items/{id}
Update an existing item.

**Parameters:**
| Parameter | Type | Required | Description |
|-----------|------|----------|-------------|
| `id` | integer | Yes | Item ID to update |

**Request Body:**
```json
{
  "name": "Updated Item Name",
  "description": "Updated description",
  "status": "COMPLETED"
}
```

**Example Request:**
```bash
PUT /api/items/123
Content-Type: application/json

{
  "name": "Updated Task",
  "description": "This task has been updated",
  "status": "COMPLETED"
}
```

**Example Response (200):**
```json
{
  "id": 123,
  "name": "Updated Task",
  "description": "This task has been updated",
  "status": "COMPLETED",
  "createdDate": "2024-01-01T10:00:00Z",
  "updatedDate": "2024-01-01T12:30:00Z"
}
```

---

### DELETE /items/{id}
Delete an item.

**Parameters:**
| Parameter | Type | Required | Description |
|-----------|------|----------|-------------|
| `id` | integer | Yes | Item ID to delete |

**Example Request:**
```bash
DELETE /api/items/123
```

**Example Response (204):**
```
No content
```

---

### GET /items/search
Search items with advanced filters.

**Parameters:**
| Parameter | Type | Description |
|-----------|------|-------------|
| `name` | string | Filter by name (partial match, case-insensitive) |
| `description` | string | Filter by description (partial match, case-insensitive) |
| `status` | string | Filter by exact status |
| `startDate` | ISO date | Filter by creation date (from) |
| `endDate` | ISO date | Filter by creation date (to) |
| `page` | integer | Page number (0-based) |
| `size` | integer | Items per page |
| `sort` | string | Sort field |
| `direction` | string | Sort direction |

**Example Request:**
```bash
GET /api/items/search?name=task&status=ACTIVE&page=0&size=10
```

**Example Response:**
```json
{
  "items": [
    {
      "id": 1,
      "name": "Active Task",
      "description": "This is an active task",
      "status": "ACTIVE",
      "createdDate": "2024-01-01T10:00:00Z",
      "updatedDate": "2024-01-01T10:00:00Z"
    }
  ],
  "currentPage": 0,
  "totalItems": 1,
  "totalPages": 1,
  "pageSize": 10,
  "hasNext": false,
  "hasPrevious": false
}
```

---

### GET /items/status/{status}
Get items filtered by status.

**Parameters:**
| Parameter | Type | Required | Description |
|-----------|------|----------|-------------|
| `status` | string | Yes | Status to filter by |
| `page` | integer | No | Page number |
| `size` | integer | No | Items per page |
| `sort` | string | No | Sort field |
| `direction` | string | No | Sort direction |

**Example Request:**
```bash
GET /api/items/status/ACTIVE?page=0&size=5
```

---

### GET /items/stats
Get statistics about items grouped by status.

**Example Request:**
```bash
GET /api/items/stats
```

**Example Response:**
```json
{
  "active": 25,
  "pending": 10,
  "completed": 50,
  "inactive": 5,
  "archived": 15
}
```

## ⚙️ Batch Jobs API

### POST /batch/jobs/start
Start a batch processing job.

**Example Request:**
```bash
POST /api/batch/jobs/start
```

**Example Response:**
```json
{
  "jobId": 12345,
  "status": "STARTED",
  "startTime": "2024-01-01T12:00:00Z",
  "endTime": null,
  "exitStatus": "UNKNOWN"
}
```

**Error Response (400):**
```json
{
  "error": {
    "code": "BATCH_JOB_ERROR",
    "message": "Failed to start batch job: Job already running"
  },
  "status": "error",
  "timestamp": "2024-01-01T12:00:00Z"
}
```

---

### GET /batch/jobs/{id}/status
Get the status of a specific batch job.

**Parameters:**
| Parameter | Type | Required | Description |
|-----------|------|----------|-------------|
| `id` | integer | Yes | Batch job ID |

**Example Request:**
```bash
GET /api/batch/jobs/12345/status
```

**Example Response:**
```json
{
  "jobId": 12345,
  "status": "COMPLETED",
  "startTime": "2024-01-01T12:00:00Z",
  "endTime": "2024-01-01T12:05:00Z",
  "exitStatus": "COMPLETED",
  "itemsProcessed": 100,
  "itemsSkipped": 2,
  "itemsFailed": 0
}
```

## 🏥 Health Check API

### GET /actuator/health
Get application health status.

**Example Request:**
```bash
GET /actuator/health
```

**Example Response:**
```json
{
  "status": "UP",
  "components": {
    "db": {
      "status": "UP",
      "details": {
        "database": "PostgreSQL",
        "validationQuery": "isValid()"
      }
    },
    "diskSpace": {
      "status": "UP",
      "details": {
        "total": 10737418240,
        "free": 5368709120,
        "threshold": 10485760,
        "path": "/app/."
      }
    }
  }
}
```

### GET /actuator/info
Get application information.

**Example Response:**
```json
{
  "app": {
    "name": "List View Application",
    "version": "1.0.0",
    "description": "A modern list view application with Spring Boot"
  },
  "java": {
    "version": "17.0.2"
  },
  "spring": {
    "version": "3.2.0"
  }
}
```

## 💻 Code Examples

### JavaScript/Fetch API

```javascript
// Get all items
async function getItems(page = 0, size = 10) {
  const response = await fetch(`/api/items?page=${page}&size=${size}`);
  return await response.json();
}

// Create a new item
async function createItem(item) {
  const response = await fetch('/api/items', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    body: JSON.stringify(item)
  });
  return await response.json();
}

// Search items
async function searchItems(filters) {
  const params = new URLSearchParams(filters);
  const response = await fetch(`/api/items/search?${params}`);
  return await response.json();
}
```

### Python/Requests

```python
import requests

BASE_URL = "http://localhost:8080/api"

# Get all items
def get_items(page=0, size=10):
    response = requests.get(f"{BASE_URL}/items", params={
        "page": page,
        "size": size
    })
    return response.json()

# Create a new item
def create_item(name, description, status="ACTIVE"):
    item = {
        "name": name,
        "description": description,
        "status": status
    }
    response = requests.post(f"{BASE_URL}/items", json=item)
    return response.json()

# Search items
def search_items(name=None, status=None):
    params = {}
    if name:
        params["name"] = name
    if status:
        params["status"] = status
    
    response = requests.get(f"{BASE_URL}/items/search", params=params)
    return response.json()
```

### Java/Spring RestTemplate

```java
@Service
public class ItemApiClient {
    
    private final RestTemplate restTemplate = new RestTemplate();
    private final String baseUrl = "http://localhost:8080/api";
    
    public PagedResponse<Item> getItems(int page, int size) {
        String url = baseUrl + "/items?page=" + page + "&size=" + size;
        return restTemplate.getForObject(url, PagedResponse.class);
    }
    
    public Item createItem(Item item) {
        String url = baseUrl + "/items";
        return restTemplate.postForObject(url, item, Item.class);
    }
    
    public Item updateItem(Long id, Item item) {
        String url = baseUrl + "/items/" + id;
        restTemplate.put(url, item);
        return item;
    }
    
    public void deleteItem(Long id) {
        String url = baseUrl + "/items/" + id;
        restTemplate.delete(url);
    }
}
```

### cURL Examples

```bash
# Get items with pagination
curl -X GET "http://localhost:8080/api/items?page=0&size=10&sort=name&direction=asc"

# Create a new item
curl -X POST "http://localhost:8080/api/items" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "New Item",
    "description": "Item description",
    "status": "ACTIVE"
  }'

# Update an item
curl -X PUT "http://localhost:8080/api/items/1" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Updated Item",
    "description": "Updated description",
    "status": "COMPLETED"
  }'

# Delete an item
curl -X DELETE "http://localhost:8080/api/items/1"

# Search items
curl -X GET "http://localhost:8080/api/items/search?name=task&status=ACTIVE"

# Get statistics
curl -X GET "http://localhost:8080/api/items/stats"

# Start batch job
curl -X POST "http://localhost:8080/api/batch/jobs/start"

# Health check
curl -X GET "http://localhost:8080/actuator/health"
```

## 📊 Rate Limiting

Currently, no rate limiting is implemented. For production use, consider implementing rate limiting using:

- Spring Boot Actuator with Micrometer
- Redis-based rate limiting
- API Gateway rate limiting

## 🔄 Versioning

The API currently doesn't include versioning. For future versions, consider:

- URL versioning: `/api/v1/items`
- Header versioning: `Accept: application/vnd.api.v1+json`
- Parameter versioning: `/api/items?version=1`

## 📝 OpenAPI/Swagger Documentation

To generate interactive API documentation, add Swagger dependencies and access:
```
http://localhost:8080/swagger-ui.html
```

---

**For more information, see the [README](README.md) and [Deployment Guide](DEPLOYMENT_GUIDE.md).**