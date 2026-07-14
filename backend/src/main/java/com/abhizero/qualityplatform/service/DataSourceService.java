package com.abhizero.qualityplatform.service;

import com.abhizero.qualityplatform.config.DataSourceFactory;
import com.abhizero.qualityplatform.dto.TableSchema;
import com.abhizero.qualityplatform.entity.DataSourceProfile;
import com.abhizero.qualityplatform.repository.DataSourceProfileRepository;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DataSourceService {

    private final DataSourceProfileRepository repository;
    private final DataSourceFactory dataSourceFactory;

    public List<DataSourceProfile> findAll() {
        return repository.findByDeletedFalse();
    }

    public DataSourceProfile findById(UUID id) {
        return repository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException("DataSource not found: " + id));
    }

    public DataSourceProfile create(DataSourceProfile dataSource) {
        return repository.save(dataSource);
    }

    public DataSourceProfile update(UUID id, DataSourceProfile updated) {
        DataSourceProfile existing = findById(id);
        existing.setName(updated.getName());
        existing.setType(updated.getType());
        existing.setConnectionConfig(updated.getConnectionConfig());
        return repository.save(existing);
    }

    public void delete(UUID id) {
        DataSourceProfile existing = findById(id);
        existing.setDeleted(true);
        repository.save(existing);
    }

    // Introspects the live database so the UI can offer table/column dropdowns
    // instead of free-text SQL. Uses JDBC metadata to stay vendor-neutral.
    public List<TableSchema> getSchema(UUID id) {
        DataSourceProfile profile = findById(id);
        HikariDataSource ds = dataSourceFactory.getOrCreate(profile);

        try (Connection conn = ds.getConnection()) {
            DatabaseMetaData meta = conn.getMetaData();
            List<TableSchema> tables = new ArrayList<>();

            try (ResultSet rs = meta.getTables(conn.getCatalog(), conn.getSchema(), "%", new String[]{"TABLE"})) {
                while (rs.next()) {
                    String tableName = rs.getString("TABLE_NAME");
                    tables.add(new TableSchema(tableName, getColumns(meta, conn, tableName)));
                }
            }
            return tables;
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to introspect schema for data source: " + profile.getName(), e);
        }
    }

    private List<TableSchema.ColumnSchema> getColumns(DatabaseMetaData meta, Connection conn, String tableName)
            throws SQLException {
        List<TableSchema.ColumnSchema> columns = new ArrayList<>();
        try (ResultSet rs = meta.getColumns(conn.getCatalog(), conn.getSchema(), tableName, "%")) {
            while (rs.next()) {
                columns.add(new TableSchema.ColumnSchema(
                        rs.getString("COLUMN_NAME"),
                        rs.getString("TYPE_NAME"),
                        isNumericType(rs.getInt("DATA_TYPE"))));
            }
        }
        return columns;
    }

    private boolean isNumericType(int sqlType) {
        return switch (sqlType) {
            case Types.TINYINT, Types.SMALLINT, Types.INTEGER, Types.BIGINT,
                 Types.FLOAT, Types.REAL, Types.DOUBLE, Types.NUMERIC, Types.DECIMAL -> true;
            default -> false;
        };
    }
}
