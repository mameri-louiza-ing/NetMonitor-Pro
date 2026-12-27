FROM eclipse-temurin:21-jre
WORKDIR /app
COPY portable/netmonitor.jar ./netmonitor.jar
COPY portable/lib ./lib
ENV BIND_ADDRESS=0.0.0.0
EXPOSE 8080
ENTRYPOINT ["java","-cp","netmonitor.jar:lib/*","dz.netmonitor.WebApp"]
