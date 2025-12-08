# Docker Compose Setup

This guide will help you run all microservices with a single command using Docker Compose.

## Prerequisites

- Docker Desktop installed and running
- Docker Compose (included with Docker Desktop)

## Services Included

- **MySQL Database** (Port 3306)
- **Auth Service** (Port 8081)
- **User Service** (Port 8082)
- **Post Service** (Port 8083)
- **Comment Service** (Port 8084)
- **Gateway** (Port 8080)

## Quick Start

### 1. Start All Services

```bash
docker-compose up -d
```

This will:
- Build Docker images for all services
- Start MySQL database
- Start all microservices
- Set up networking between services

### 2. View Logs

```bash
# View all logs
docker-compose logs -f

# View specific service logs
docker-compose logs -f user-service
docker-compose logs -f post-service
docker-compose logs -f comment-service
```

### 3. Check Service Status

```bash
docker-compose ps
```

### 4. Stop All Services

```bash
docker-compose down
```

### 5. Stop and Remove Volumes (Clean Start)

```bash
docker-compose down -v
```

## Service URLs

- **Gateway**: http://localhost:8080
- **Auth Service**: http://localhost:8081
- **User Service**: http://localhost:8082
- **Post Service**: http://localhost:8083
- **Comment Service**: http://localhost:8084
- **MySQL**: localhost:3306

## Gateway Routes

Access all services through the Gateway at port 8080:

- User Service: http://localhost:8080/user/**
- Post Service: http://localhost:8080/posts/**
- Comment Service: http://localhost:8080/comments/**

## API Endpoints

### Post Service (via Gateway: http://localhost:8080/posts)

- `POST /posts` - Create post
- `GET /posts` - Get all posts
- `GET /posts/{id}` - Get post by ID
- `GET /posts/user/{userId}` - Get posts by user
- `PUT /posts/{id}` - Update post
- `DELETE /posts/{id}` - Delete post

### Comment Service (via Gateway: http://localhost:8080/comments)

- `POST /comments` - Create comment
- `GET /comments` - Get all comments
- `GET /comments/{id}` - Get comment by ID
- `GET /comments/post/{postId}` - Get comments by post
- `GET /comments/user/{userId}` - Get comments by user
- `PUT /comments/{id}` - Update comment
- `DELETE /comments/{id}` - Delete comment

## Troubleshooting

### Services not starting

```bash
# Check logs for errors
docker-compose logs

# Restart specific service
docker-compose restart post-service
```

### Database connection issues

```bash
# Check MySQL is healthy
docker-compose ps mysql

# Wait for MySQL to be fully ready (takes ~30 seconds on first start)
```

### Rebuild after code changes

```bash
# Rebuild and restart all services
docker-compose up -d --build

# Rebuild specific service
docker-compose up -d --build post-service
```

### Clean restart

```bash
# Stop everything and remove volumes
docker-compose down -v

# Start fresh
docker-compose up -d
```

## Development Tips

1. **Hot Reload**: For development, you may want to run services locally instead of in Docker
2. **Database Persistence**: MySQL data is stored in a Docker volume and persists between restarts
3. **Network**: All services communicate through the `microservices-network` bridge network
4. **Health Checks**: MySQL has health checks to ensure services start in the correct order

## Environment Variables

All services are configured via environment variables in `docker-compose.yaml`. You can modify:

- Database credentials
- Service ports
- Gateway routes
- JPA settings

## Notes

- First startup may take 5-10 minutes to build all images
- MySQL initialization takes ~30 seconds
- Services will automatically restart if they crash
- All services use the same MySQL database: `calorie_db`
