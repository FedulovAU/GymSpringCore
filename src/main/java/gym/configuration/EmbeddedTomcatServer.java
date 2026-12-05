package gym.configuration;

import gym.service.exception.EmbeddedServerException;
import lombok.extern.slf4j.Slf4j;
import org.apache.catalina.LifecycleException;
import org.apache.catalina.core.StandardContext;
import org.apache.catalina.startup.Tomcat;
import org.springframework.context.ApplicationContext;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.DispatcherServlet;

@Slf4j
@Component
public class EmbeddedTomcatServer implements SmartLifecycle {

    private static final String DISPATCHER_SERVLET_NAME = "dispatcher";

    private final ServerConfigurationProperties properties;
    private final ApplicationContext rootContext;
    private Tomcat tomcat;
    private AnnotationConfigWebApplicationContext webContext;

    public EmbeddedTomcatServer(ServerConfigurationProperties properties, ApplicationContext rootContext) {
        this.properties = properties;
        this.rootContext = rootContext;
    }

    @Override
    public void start() {
        webContext = new AnnotationConfigWebApplicationContext();
        webContext.setParent(rootContext);
        webContext.setClassLoader(rootContext.getClassLoader());
        webContext.register(WebConfig.class);

        tomcat = new Tomcat();
        tomcat.setBaseDir(properties.baseDir());
        tomcat.setPort(properties.port());
        tomcat.getConnector();

        var servletContext = (StandardContext) tomcat.addContext(properties.contextPath(), null);
        servletContext.setFailCtxIfServletStartFails(true);
        var dispatcherServlet = new DispatcherServlet(webContext);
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
        } finally {
            webContext.close();
        }
        tomcat = null;
        webContext = null;
        log.info("stop completed, port={}.", properties.port());
    }

    @Override
    public boolean isRunning() {
        return tomcat != null;
    }
}
