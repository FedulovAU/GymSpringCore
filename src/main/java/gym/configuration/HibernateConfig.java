package gym.configuration;

import org.hibernate.SessionFactory;
import org.hibernate.cfg.MappingSettings;
import org.hibernate.cfg.SchemaToolingSettings;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.orm.jpa.hibernate.HibernateTransactionManager;
import org.springframework.orm.jpa.hibernate.LocalSessionFactoryBean;

import javax.sql.DataSource;
import java.util.Properties;

@Configuration
public class HibernateConfig {

    private final HibernateConfigurationProperties properties;

    public HibernateConfig(HibernateConfigurationProperties properties) {
        this.properties = properties;
    }

    @Bean
    public LocalSessionFactoryBean entityManagerFactory(DataSource dataSource) {
        var sessionFactory = new LocalSessionFactoryBean();
        sessionFactory.setDataSource(dataSource);
        sessionFactory.setPackagesToScan(properties.entityPackage());
        sessionFactory.setHibernateProperties(hibernateProperties());
        return sessionFactory;
    }

    @Bean
    public HibernateTransactionManager transactionManager(SessionFactory sessionFactory) {
        return new HibernateTransactionManager(sessionFactory);
    }

    private Properties hibernateProperties() {
        var hibernateProperties = new Properties();
        hibernateProperties.put(SchemaToolingSettings.JAKARTA_HBM2DDL_DATABASE_ACTION, properties.databaseAction());
        hibernateProperties.put(MappingSettings.PHYSICAL_NAMING_STRATEGY, properties.physicalNamingStrategy());
        return hibernateProperties;
    }
}
