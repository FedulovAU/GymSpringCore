FROM tomcat:11.0-jdk25-temurin AS tomcat

FROM eclipse-temurin:27-jre

ENV CATALINA_HOME=/usr/local/tomcat
ENV PATH=$CATALINA_HOME/bin:$PATH

COPY --from=tomcat $CATALINA_HOME $CATALINA_HOME
COPY target/ROOT.war $CATALINA_HOME/webapps/ROOT.war

WORKDIR $CATALINA_HOME
EXPOSE 8080
CMD ["catalina.sh", "run"]
