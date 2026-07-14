package com.abhizero.qualityplatform.controller;

import com.abhizero.qualityplatform.dto.TableSchema;
import com.abhizero.qualityplatform.entity.DataSourceProfile;
import com.abhizero.qualityplatform.service.DataSourceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/datasources")
@RequiredArgsConstructor
@Tag(name = "Data Sources", description = "Register and manage external database connections")
public class DataSourceController {

    private final DataSourceService service;

    @GetMapping
    @Operation(summary = "List all registered data sources")
    public ResponseEntity<List<DataSourceProfile>> findAll() {
        return ResponseEntity.ok(service.findAll());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a data source by ID")
    public ResponseEntity<DataSourceProfile> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @PostMapping
    @Operation(summary = "Register a new data source")
    public ResponseEntity<DataSourceProfile> create(@RequestBody DataSourceProfile dataSource) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(dataSource));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing data source")
    public ResponseEntity<DataSourceProfile> update(@PathVariable UUID id,
                                                    @RequestBody DataSourceProfile dataSource) {
        return ResponseEntity.ok(service.update(id, dataSource));
    }

    @GetMapping("/{id}/schema")
    @Operation(summary = "Introspect tables and columns of a data source",
               description = "Connects to the live database and returns its tables/columns so rules can be built from dropdowns instead of raw SQL.")
    public ResponseEntity<List<TableSchema>> schema(@PathVariable UUID id) {
        return ResponseEntity.ok(service.getSchema(id));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Soft-delete a data source")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
