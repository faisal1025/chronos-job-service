#---------------BUILD-----------------
FROM eclipse-temurin:17-jdk AS build
WORKDIR /JobService
COPY build.gradle settings.gradle ./
COPY gradlew ./
COPY gradle ./gradle
# 3️⃣ Give permission
RUN chmod +x gradlew
RUN ./gradlew dependencies --no-daemon
COPY src ./src
RUN ./gradlew build --no-daemon
#-------------RUN---------------------
FROM eclipse-temurin:17-jdk
WORKDIR /JobService
COPY --from=build /JobService/build/libs/*.jar jobservice.jar
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "jobservice.jar"]
CMD ["--spring.profiles.active=prod"]
