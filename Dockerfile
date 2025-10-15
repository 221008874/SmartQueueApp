# Step 1: Use a lightweight Java 17 runtime
FROM eclipse-temurin:17-jre-alpine

# Step 2: Create a folder inside the container called /app
WORKDIR /app

# Step 3: Copy your Spring Boot JAR file into the container
COPY target/*.jar app.jar

# Step 4: Tell the container to open port 8080 (where your app runs)
EXPOSE 8080

# Step 5: Command to run your app when the container starts
ENTRYPOINT ["java", "-jar", "app.jar"]