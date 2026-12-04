package gym.configuration;

import gym.service.exception.EmbeddedServerException;
import lombok.extern.slf4j.Slf4j;
import org.apache.catalina.LifecycleException;
import org.apache.catalina.startup.Tomcat;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.DispatcherServlet;

@Slf4j
@Component
public class EmbeddedTomcatServer implements SmartLifecycle {

    private static final String DISPATCHER_SERVLET_NAME = "dispatcher";

    private final ServerConfigurationProperties properties;
    private final WebApplicationContext applicationContext;
    private Tomcat tomcat;

    public EmbeddedTomcatServer(ServerConfigurationProperties properties, WebApplicationContext applicationContext) {
        this.properties = properties;
        this.applicationContext = applicationContext;
    }

    @Override
    public void start() {
        tomcat = new Tomcat();
        tomcat.setBaseDir(properties.baseDir());
        tomcat.setPort(properties.port());
        tomcat.getConnector();

        var servletContext = tomcat.addContext(properties.contextPath(), null);
        var dispatcherServlet = new DispatcherServlet(applicationContext);
        var registration = Tomcat.addServlet(servletContext, DISPATCHER_SERVLET_NAME, dispatcherServlet);
        registration.setLoadOnStartup(1);
        servletContext.addServletMappingDecoded("/", DISPATCHER_SERVLET_NAME);

        try {
            tomcat.start();
        } catch (LifecycleException e) {
            throw new EmbeddedServerException("Embedded Tomcat failed to start.", e);
        }
        Thread.ofPlatform()
                .name("tomcat-await")
                .daemon(false)
                .start(tomcat.getServer()::await);
        log.info("start completed, port={}.", properties.port());
    }

    @Override
    public void stop() {
        try {
            tomcat.stop();
            tomcat.destroy();
        } catch (LifecycleException e) {
            throw new EmbeddedServerException("Embedded Tomcat failed to stop.", e);
        }
        tomcat = null;
        log.info("stop completed, port={}.", properties.port());
    }

    @Override
    public boolean isRunning() {
        return tomcat != null;
    }
}
