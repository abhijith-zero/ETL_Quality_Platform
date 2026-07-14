package com.abhizero.qualityplatform.controller;

import com.abhizero.qualityplatform.dto.ExecutionStatusResponse;
import com.abhizero.qualityplatform.dto.ExecutionTriggerResponse;
import com.abhizero.qualityplatform.entity.TestExecution;
import com.abhizero.qualityplatform.entity.TestResult;
import com.abhizero.qualityplatform.service.ValidationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/validation")
@RequiredArgsConstructor
@Tag(name = "Validation", description = "Trigger suite executions and poll results")
public class ValidationController {

    private final ValidationService validationService;

    @PostMapping("/run/{suiteId}")
    @Operation(summary = "Trigger a validation suite run",
               description = "Returns immediately with an execution_id. Processing runs in the background.")
    public ResponseEntity<ExecutionTriggerResponse> run(
            @PathVariable UUID suiteId,
            @RequestParam(defaultValue = "API") String triggeredBy) {

        TestExecution execution = validationService.triggerSuite(suiteId, triggeredBy);
        return ResponseEntity.accepted()
                .body(new ExecutionTriggerResponse(execution.getId(), execution.getStatus().name()));
    }

    @GetMapping("/status/{executionId}")
    @Operation(summary = "Poll the status of a validation run")
    public ResponseEntity<ExecutionStatusResponse> status(@PathVariable UUID executionId) {
        TestExecution execution = validationService.getStatus(executionId);
        return ResponseEntity.ok(new ExecutionStatusResponse(
                execution.getId(),
                execution.getStatus().name(),
                execution.getStartedAt(),
                execution.getCompletedAt()
        ));
    }

    @GetMapping("/results/{executionId}")
    @Operation(summary = "Fetch the detailed results of a completed execution")
    public ResponseEntity<List<TestResult>> results(@PathVariable UUID executionId) {
        return ResponseEntity.ok(validationService.getResults(executionId));
    }
}
