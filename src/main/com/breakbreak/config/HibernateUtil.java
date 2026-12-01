package main.com.breakbreak.config;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.SharedCacheMode;
import jakarta.persistence.ValidationMode;
import jakarta.persistence.spi.ClassTransformer;
import jakarta.persistence.spi.PersistenceUnitInfo;
import jakarta.persistence.spi.PersistenceUnitTransactionType;
import main.com.breakbreak.entity.Level;
import main.com.breakbreak.entity.Score;
import org.hibernate.jpa.HibernatePersistenceProvider;

import javax.sql.DataSource;
import java.io.File;
import java.net.URL;
import java.util.Collections;
import java.util.List;
import java.util.Properties;

public final class HibernateUtil {
    private static final String PERSISTENCE_UNIT_NAME = "SQLitePU";
    private static EntityManagerFactory factory;

    private HibernateUtil() {}

    public static synchronized EntityManagerFactory getEntityManagerFactory() {
        if (factory == null) {
            try {
                File dataDir = new File("./datos");
                if (!dataDir.exists()) dataDir.mkdirs();

                Properties props = new Properties();
                props.put("jakarta.persistence.jdbc.driver", "org.sqlite.JDBC");
                props.put("jakarta.persistence.jdbc.url", "jdbc:sqlite:./datos/brickbreak.db");
                props.put("jakarta.persistence.jdbc.user", "");
                props.put("jakarta.persistence.jdbc.password", "");
                props.put("hibernate.dialect", "org.hibernate.community.dialect.SQLiteDialect");
                props.put("hibernate.show_sql", "true");
                props.put("hibernate.format_sql", "true");
                props.put("hibernate.hbm2ddl.auto", "update");

                PersistenceUnitInfo pui = new PersistenceUnitInfo() {
                    @Override public String getPersistenceUnitName() { return PERSISTENCE_UNIT_NAME; }
                    @Override public String getPersistenceProviderClassName() { return HibernatePersistenceProvider.class.getName(); }
                    @Override public PersistenceUnitTransactionType getTransactionType() { return PersistenceUnitTransactionType.RESOURCE_LOCAL; }
                    @Override public DataSource getJtaDataSource() { return null; }
                    @Override public DataSource getNonJtaDataSource() { return null; }
                    @Override public List<String> getMappingFileNames() { return Collections.emptyList(); }
                    @Override public List<URL> getJarFileUrls() { return Collections.emptyList(); }
                    @Override public URL getPersistenceUnitRootUrl() { return null; }
                    @Override public List<String> getManagedClassNames() {
                        return List.of(Level.class.getName(), Score.class.getName());
                    }
                    @Override public boolean excludeUnlistedClasses() { return false; }
                    @Override public SharedCacheMode getSharedCacheMode() { return SharedCacheMode.UNSPECIFIED; }
                    @Override public ValidationMode getValidationMode() { return ValidationMode.AUTO; }
                    @Override public Properties getProperties() { return props; }
                    @Override public String getPersistenceXMLSchemaVersion() { return "3.0"; }
                    @Override public ClassLoader getClassLoader() { return Thread.currentThread().getContextClassLoader(); }
                    @Override public void addTransformer(ClassTransformer transformer) {}
                    @Override public ClassLoader getNewTempClassLoader() { return null; }
                };

                factory = new HibernatePersistenceProvider().createContainerEntityManagerFactory(pui, props);
                System.out.println("[HibernateUtil] Base de datos SQLite conectada exitosamente.");
            } catch (Exception e) {
                System.err.println("[HibernateUtil] Error al inicializar EntityManagerFactory: " + e.getMessage());
                e.printStackTrace();
            }
        }
        return factory;
    }

    public static synchronized void shutdown() {
        if (factory != null && factory.isOpen()) {
            factory.close();
        }
    }
}

