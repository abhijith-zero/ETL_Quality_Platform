package com.abhizero.qualityplatform.config;

import com.abhizero.qualityplatform.entity.DataSourceProfile;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class DataSourceFactory {

    private final ObjectMapper objectMapper;

    @Value("${app.datasource-pool.max-pool-size}")
    private int maxPoolSize;

    @Value("${app.datasource-pool.connection-timeout}")
    private long connectionTimeout;

    // Keyed by DataSourceProfile ID so the same external DB is not pooled twice
    private final Map<UUID, HikariDataSource> pool = new ConcurrentHashMap<>();

    public HikariDataSource getOrCreate(DataSourceProfile profile) {
        return pool.computeIfAbsent(profile.getId(), id -> build(profile));
    }

    public void release(UUID profileId) {
        HikariDataSource ds = pool.remove(profileId);
        if (ds != null && !ds.isClosed()) {
            ds.close();
        }
    }

    private HikariDataSource build(DataSourceProfile profile) {
        try {
            Map<String, Object> cfg = objectMapper.readValue(
                    profile.getConnectionConfig(),
                    new TypeReference<>() {}
            );

            String host     = (String) cfg.get("host");
            int    port     = (int)    cfg.get("port");
            String database = (String) cfg.get("database");
            String username = (String) cfg.get("username");
            String password = (String) cfg.get("password");

            String jdbcUrl = buildJdbcUrl(profile.getType().name(), host, port, database);

            HikariConfig config = new HikariConfig();
            config.setJdbcUrl(jdbcUrl);
            config.setUsername(username);
            config.setPassword(password);
            config.setMaximumPoolSize(maxPoolSize);
            config.setConnectionTimeout(connectionTimeout);
            // Forces a 5-minute query limit at the DB session level, not just the Java side
            config.setConnectionInitSql("SET statement_timeout = '300000'");
            config.setPoolName("qp-pool-" + profile.getId());

            return new HikariDataSource(config);

        } catch (Exception e) {
            throw new RuntimeException("Failed to build connection pool for: " + profile.getName(), e);
        }
    }

    private String buildJdbcUrl(String type, String host, int port, String database) {
        return switch (type) {
            case "POSTGRES"  -> "jdbc:postgresql://%s:%d/%s".formatted(host, port, database);
            case "MYSQL"     -> "jdbc:mysql://%s:%d/%s".formatted(host, port, database);
            case "ORACLE"    -> "jdbc:oracle:thin:@%s:%d:%s".formatted(host, port, database);
            case "SNOWFLAKE" -> "jdbc:snowflake://%s.snowflakecomputing.com/?db=%s".formatted(host, database);
            default -> throw new IllegalArgumentException("Unsupported data source type: " + type);
        };
    }
}
