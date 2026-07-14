package com.abhizero.qualityplatform.controller;

import com.abhizero.qualityplatform.dto.RuleDataSourceRequest;
import com.abhizero.qualityplatform.entity.RuleDataSource;
import com.abhizero.qualityplatform.entity.TestRule;
import com.abhizero.qualityplatform.service.TestRuleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@Tag(name = "Test Rules", description = "Define validation rules within a suite")
public class TestRuleController {

    private final TestRuleService service;

    @GetMapping("/api/v1/suites/{suiteId}/rules")
    @Operation(summary = "List all rules in a suite")
    public ResponseEntity<List<TestRule>> findBySuite(@PathVariable UUID suiteId) {
        return ResponseEntity.ok(service.findBySuite(suiteId));
    }

    @PostMapping("/api/v1/suites/{suiteId}/rules")
    @Operation(summary = "Add a rule to a suite")
    public ResponseEntity<TestRule> create(@PathVariable UUID suiteId,
                                           @RequestBody TestRule rule) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(suiteId, rule));
    }

    @PutMapping("/api/v1/rules/{id}")
    @Operation(summary = "Update a rule")
    public ResponseEntity<TestRule> update(@PathVariable UUID id,
                                           @RequestBody TestRule rule) {
        return ResponseEntity.ok(service.update(id, rule));
    }

    @DeleteMapping("/api/v1/rules/{id}")
    @Operation(summary = "Soft-delete a rule")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/v1/rules/{ruleId}/datasources")
    @Operation(summary = "List the data sources assigned to a rule")
    public ResponseEntity<List<RuleDataSource>> findDataSources(@PathVariable UUID ruleId) {
        return ResponseEntity.ok(service.findDataSources(ruleId));
    }

    @PostMapping("/api/v1/rules/{ruleId}/datasources")
    @Operation(summary = "Assign a data source (with alias + role) to a rule")
    public ResponseEntity<RuleDataSource> assignDataSource(@PathVariable UUID ruleId,
                                                            @RequestBody RuleDataSourceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.assignDataSource(ruleId, request));
    }

    @DeleteMapping("/api/v1/rules/{ruleId}/datasources/{sourceAlias}")
    @Operation(summary = "Unassign a data source from a rule")
    public ResponseEntity<Void> removeDataSource(@PathVariable UUID ruleId, @PathVariable String sourceAlias) {
        service.removeDataSource(ruleId, sourceAlias);
        return ResponseEntity.noContent().build();
    }
}
