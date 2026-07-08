# ============================================================================
# 旅行攻略与 AI 行程规划平台 - Dockerfile
#
# Multi-stage build:
#   Stage 1: Compile Java sources with javac (no Maven/Gradle needed)
#   Stage 2: Minimal runtime with Tomcat 9 + JDK 11
#
# 前置准备（在国内网络环境下执行一次）：
#   mkdir -p lib
#   curl -o lib/mysql-connector-java-8.0.30.jar \
#     https://maven.aliyun.com/repository/public/mysql/mysql-connector-java/8.0.33/mysql-connector-java-8.0.33.jar
#   curl -o lib/javax.servlet-api-4.0.1.jar \
#     https://maven.aliyun.com/repository/public/javax/servlet/javax.servlet-api/4.0.1/javax.servlet-api-4.0.1.jar
# ============================================================================

# ----------------------------------------------------------------------------
# Stage 1 - Build
# ----------------------------------------------------------------------------
FROM tomcat:9.0-jdk11-temurin AS builder

WORKDIR /build

# Copy pre-downloaded JDBC driver (avoids network issues inside Docker)
COPY lib/ ./lib/

# Copy only the source tree
COPY src/ ./src/

# Create output directory structure for exploded WAR
RUN mkdir -p output/WEB-INF/classes output/WEB-INF/lib

# Compile all Java sources in one pass.
# Classpath = Tomcat's built-in servlet-api.jar + pre-downloaded mysql-connector
RUN find src/main/java -name "*.java" > sources.txt \
    && javac -encoding UTF-8 \
             -cp /usr/local/tomcat/lib/servlet-api.jar:lib/mysql-connector-java-8.0.30.jar \
             -d output/WEB-INF/classes \
             @sources.txt \
    && rm sources.txt

# Copy webapp resources (JSP, CSS, JS, WEB-INF/web.xml) into exploded WAR
RUN cp -r src/main/webapp/* output/ \
    && cp lib/mysql-connector-java-8.0.30.jar output/WEB-INF/lib/

# ----------------------------------------------------------------------------
# Stage 2 - Runtime
# ----------------------------------------------------------------------------
FROM tomcat:9.0-jdk11-temurin

# Remove default ROOT application
RUN rm -rf /usr/local/tomcat/webapps/ROOT

# Deploy exploded WAR as ROOT context
COPY --from=builder /build/output /usr/local/tomcat/webapps/ROOT

# Copy MySQL JDBC driver into Tomcat's shared lib directory
COPY --from=builder /build/lib/mysql-connector-java-8.0.30.jar /usr/local/tomcat/lib/

# Add entrypoint script that waits for MySQL before starting Tomcat
COPY docker-entrypoint.sh /usr/local/bin/docker-entrypoint.sh
RUN chmod +x /usr/local/bin/docker-entrypoint.sh

EXPOSE 8080

ENV CATALINA_OPTS="-Dfile.encoding=UTF-8 -Duser.timezone=Asia/Shanghai"

ENTRYPOINT ["/usr/local/bin/docker-entrypoint.sh"]
CMD ["catalina.sh", "run"]
