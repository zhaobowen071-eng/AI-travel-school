# ============================================================================
# 旅行攻略与 AI 行程规划平台 - Dockerfile
#
# Multi-stage build:
#   Stage 1: Compile Java sources with javac (no Maven/Gradle needed)
#   Stage 2: Minimal runtime with Tomcat 9 + JDK 11
#
# Builder image includes JDK + build tools;
# Runtime image reuses the same base (Tomcat 9 + JDK 11 slim).
# ============================================================================

# ----------------------------------------------------------------------------
# Stage 1 - Build
# ----------------------------------------------------------------------------
FROM tomcat:9.0-jdk11-temurin AS builder

# Define build-time arguments with defaults
ARG MYSQL_CONNECTOR_VERSION=8.0.33
ARG MAVEN_CENTRAL=https://repo1.maven.org/maven2

WORKDIR /build

# Download mysql-connector-java from Maven Central
RUN apt-get update \
    && apt-get install -y --no-install-recommends wget \
    && rm -rf /var/lib/apt/lists/* \
    && wget -q -O mysql-connector-java.jar \
       "${MAVEN_CENTRAL}/mysql/mysql-connector-java/${MYSQL_CONNECTOR_VERSION}/mysql-connector-java-${MYSQL_CONNECTOR_VERSION}.jar"

# Copy only the source tree (excludes database/, shared/ etc.)
COPY src/ ./src/

# Create output directory structure for exploded WAR
RUN mkdir -p output/WEB-INF/classes output/WEB-INF/lib

# Compile all Java sources in one pass.
# Classpath = Tomcat's built-in servlet-api.jar + mysql-connector-java.jar
RUN find src/main/java -name "*.java" > sources.txt \
    && javac -encoding UTF-8 \
             -cp /usr/local/tomcat/lib/servlet-api.jar:mysql-connector-java.jar \
             -d output/WEB-INF/classes \
             @sources.txt \
    && rm sources.txt

# Copy webapp resources (JSP, CSS, JS, WEB-INF/web.xml) into exploded WAR
RUN cp -r src/main/webapp/* output/ \
    && cp mysql-connector-java.jar output/WEB-INF/lib/

# ----------------------------------------------------------------------------
# Stage 2 - Runtime
# ----------------------------------------------------------------------------
FROM tomcat:9.0-jdk11-temurin

# Remove default ROOT application
RUN rm -rf /usr/local/tomcat/webapps/ROOT

# Deploy exploded WAR as ROOT context
COPY --from=builder /build/output /usr/local/tomcat/webapps/ROOT

# Copy MySQL JDBC driver into Tomcat's shared lib directory
COPY --from=builder /build/mysql-connector-java.jar /usr/local/tomcat/lib/

# Add entrypoint script that waits for MySQL before starting Tomcat
COPY docker-entrypoint.sh /usr/local/bin/docker-entrypoint.sh
RUN chmod +x /usr/local/bin/docker-entrypoint.sh

EXPOSE 8080

ENV CATALINA_OPTS="-Dfile.encoding=UTF-8 -Duser.timezone=Asia/Shanghai"

ENTRYPOINT ["/usr/local/bin/docker-entrypoint.sh"]
CMD ["catalina.sh", "run"]
