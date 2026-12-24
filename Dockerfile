# syntax=docker/dockerfile:1
FROM tomcat:9.0-jdk11-temurin AS builder

WORKDIR /build

# Pin Connector/J so a fresh checkout can build without a local lib directory.
ADD --checksum=sha256:e2a3b2fc726a1ac64e998585db86b30fa8bf3f706195b78bb77c5f99bf877bd9 \
    https://maven.aliyun.com/repository/public/com/mysql/mysql-connector-j/8.0.33/mysql-connector-j-8.0.33.jar /build/lib/mysql-connector-j-8.0.33.jar

# Copy only the source tree
COPY src/ ./src/

# Create output directory structure for exploded WAR
RUN mkdir -p output/WEB-INF/classes output/WEB-INF/lib

# Compile all Java sources in one pass.
# Classpath = Tomcat's built-in servlet-api.jar + MySQL Connector/J
RUN find src/main/java -name "*.java" > sources.txt \
    && javac -encoding UTF-8 \
             -cp /usr/local/tomcat/lib/servlet-api.jar:lib/mysql-connector-j-8.0.33.jar \
             -d output/WEB-INF/classes \
             @sources.txt \
    && rm sources.txt

# Copy webapp resources (JSP, CSS, JS, WEB-INF/web.xml) into exploded WAR
RUN cp -r src/main/webapp/* output/ \
    && cp lib/mysql-connector-j-8.0.33.jar output/WEB-INF/lib/

# ----------------------------------------------------------------------------
# Stage 2 - Runtime
# ----------------------------------------------------------------------------
FROM tomcat:9.0-jdk11-temurin

# Remove default ROOT application
RUN rm -rf /usr/local/tomcat/webapps/ROOT

# Deploy exploded WAR as ROOT context
COPY --from=builder /build/output /usr/local/tomcat/webapps/ROOT

# Add entrypoint script that waits for MySQL before starting Tomcat
COPY docker-entrypoint.sh /usr/local/bin/docker-entrypoint.sh
RUN chmod +x /usr/local/bin/docker-entrypoint.sh

EXPOSE 8080

ENV CATALINA_OPTS="-Dfile.encoding=UTF-8 -Duser.timezone=Asia/Shanghai"

ENTRYPOINT ["/usr/local/bin/docker-entrypoint.sh"]
CMD ["catalina.sh", "run"]
