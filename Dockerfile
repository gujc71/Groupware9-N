FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src src
RUN mvn -B -q -DskipTests package && mv target/*.war /app.war

FROM eclipse-temurin:25-jre
ENV TZ=Asia/Seoul
# 첨부파일(message.properties의 info.filePath)과 암호화 키를 두는 곳. 볼륨으로 보관한다.
RUN useradd -m -u 1001 groupware && mkdir -p /home/gujc/workspace/fileupload /home/groupware/.groupware9 \
    && chown -R groupware /home/gujc /home/groupware
USER groupware
WORKDIR /home/groupware
COPY --from=build /app.war app.war
VOLUME ["/home/gujc/workspace/fileupload", "/home/groupware/.groupware9"]
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.war"]
