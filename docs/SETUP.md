# Setup Guide

## Prerequisites

| Tool | Minimum Version | Check |
|---|---|---|
| Java JDK | 17 | `java -version` |
| Apache Maven | 3.9 | `mvn -version` |
| Git | Any | `git --version` |

---

## 1. Clone the Repository

```bash
git clone https://github.com/yourusername/java-songs-downloader.git
cd java-songs-downloader
```

---

## 2. Build the Project

```bash
mvn clean package -DskipTests
```

A runnable JAR is created at `target/songs-downloader-1.0.0.jar`.

---

## 3. Run the Application

### Option A — Maven (development)

```bash
mvn spring-boot:run
```

### Option B — JAR (production/demo)

```bash
java -jar target/songs-downloader-1.0.0.jar
```

### Option C — Custom properties at runtime

```bash
java -jar target/songs-downloader-1.0.0.jar \
  --downloader.output-directory=/music \
  --downloader.crawl.max-depth=5 \
  --downloader.download.pool.max-size=100
```

---

## 4. Verify the Application is Running

```bash
# Health check
curl http://localhost:8080/actuator/health

# Expected output:
# {"status":"UP","components":{"db":{"status":"UP"},"diskSpace":{"status":"UP"}}}
```

---

## 5. Access the Interfaces

| Interface | URL |
|---|---|
| **Swagger UI** | http://localhost:8080/swagger-ui.html |
| **OpenAPI JSON** | http://localhost:8080/api-docs |
| **H2 Console** | http://localhost:8080/h2-console |
| **Actuator** | http://localhost:8080/actuator |

**H2 Console settings** (JDBC URL: `jdbc:h2:mem:songsdb`, Username: `sa`, Password: *(empty)*)

---

## 6. Run Tests

```bash
mvn test
```

---

## 7. Output Directory

Downloaded songs are saved to the `downloads/` folder in the working directory, organized by movie:

```
downloads/
├── Dilwale_Dulhania_Le_Jayenge/
│   ├── Tujhe_Dekha_To.mp3
│   └── Mehndi_Laga_Ke_Rakhna.mp3
└── Kabhi_Khushi_Kabhie_Gham/
    └── Bole_Chudiyan.mp3
```

Change the folder via:
```properties
# application.properties
downloader.output-directory=D:/Music/Bollywood
```

---

## Troubleshooting

### `java.lang.UnsupportedClassVersionError`

Your JRE is older than 17. Install JDK 17+ and set `JAVA_HOME`.

### Port 8080 already in use

```bash
# Change the port
java -jar target/songs-downloader-1.0.0.jar --server.port=9090
```

### Downloads failing with HTTP 403

The target site may block bot traffic. Adjust the user-agent:
```properties
downloader.user-agent=Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36
```
