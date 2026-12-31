package gym.client;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.http.client.autoconfigure.service.HttpServiceClientProperties;
import org.springframework.cloud.client.loadbalancer.DeferringLoadBalancerInterceptor;
import org.springframework.cloud.client.loadbalancer.LoadBalancerRestClientHttpServiceGroupConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.service.registry.HttpServiceGroup;
import org.springframework.web.service.registry.ImportHttpServices;

@Configuration
@ImportHttpServices(
        group = AnalyticsClientConfiguration.ANALYTICS_GROUP,
        types = AnalyticsClient.class,
        clientType = HttpServiceGroup.ClientType.REST_CLIENT)
public class AnalyticsClientConfiguration {
    public static final String ANALYTICS_GROUP = "analytics";
}
