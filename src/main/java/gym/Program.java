package gym;

import gym.configuration.AppConfig;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;

public class Program {

    public static void main(String[] args) {
        var context = new AnnotationConfigWebApplicationContext();
        context.register(AppConfig.class);
        context.registerShutdownHook();
        context.refresh();
    }
}
