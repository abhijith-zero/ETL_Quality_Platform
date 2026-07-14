package com.abhizero.qualityplatform.controller;

import com.abhizero.qualityplatform.entity.TestSuite;
import com.abhizero.qualityplatform.service.TestSuiteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/suites")
@RequiredArgsConstructor
@Tag(name = "Test Suites", description = "Create and manage logical groupings of test rules")
public class TestSuiteController {

    private final TestSuiteService service;

    @GetMapping
    @Operation(summary = "List all test suites")
    public ResponseEntity<List<TestSuite>> findAll() {
        return ResponseEntity.ok(service.findAll());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a test suite by ID")
    public ResponseEntity<TestSuite> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @PostMapping
    @Operation(summary = "Create a new test suite")
    public ResponseEntity<TestSuite> create(@RequestBody TestSuite suite) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(suite));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a test suite")
    public ResponseEntity<TestSuite> update(@PathVariable UUID id,
                                            @RequestBody TestSuite suite) {
        return ResponseEntity.ok(service.update(id, suite));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Soft-delete a test suite")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
