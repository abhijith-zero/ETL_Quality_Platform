package com.abhizero.qualityplatform.service;

import com.abhizero.qualityplatform.entity.TestExecution;
import com.abhizero.qualityplatform.entity.TestResult;
import com.abhizero.qualityplatform.entity.TestRule;
import com.abhizero.qualityplatform.entity.TestSuite;
import com.abhizero.qualityplatform.enums.ExecutionStatus;
import com.abhizero.qualityplatform.engine.DiffEngine;
import com.abhizero.qualityplatform.engine.ReconEngine;
import com.abhizero.qualityplatform.repository.TestExecutionRepository;
import com.abhizero.qualityplatform.repository.TestResultRepository;
import com.abhizero.qualityplatform.repository.TestRuleRepository;
import com.abhizero.qualityplatform.repository.TestSuiteRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executor;

@Service
@RequiredArgsConstructor
@Slf4j
public class ValidationService {

    private final TestSuiteRepository suiteRepository;
    private final TestRuleRepository ruleRepository;
    private final TestExecutionRepository executionRepository;
    private final TestResultRepository resultRepository;
    private final ReconEngine reconEngine;
    private final DiffEngine diffEngine;
    @Qualifier("suiteExecutor")
    private final Executor suiteExecutor;

    // Called by the controller — creates the execution record and returns
    // immediately. The run is submitted to the executor explicitly rather than
    // via @Async: a self-invoked @Async method bypasses the Spring proxy and
    // silently runs synchronously.
    public TestExecution triggerSuite(UUID suiteId, String triggeredBy) {
        TestSuite suite = suiteRepository.findByIdAndDeletedFalse(suiteId)
                .orElseThrow(() -> new EntityNotFoundException("TestSuite not found: " + suiteId));

        TestExecution execution = new TestExecution();
        execution.setSuite(suite);
        execution.setStatus(ExecutionStatus.PENDING);
        execution.setTriggeredBy(triggeredBy);
        execution = executionRepository.save(execution);

        UUID executionId = execution.getId();
        suiteExecutor.execute(() -> processExecution(executionId));
        return execution;
    }

    // Runs in a background thread — works through each active rule in the suite
    public void processExecution(UUID executionId) {
        TestExecution execution = executionRepository.findById(executionId)
                .orElseThrow(() -> new EntityNotFoundException("Execution not found: " + executionId));

        execution.setStatus(ExecutionStatus.RUNNING);
        executionRepository.save(execution);

        try {
            List<TestRule> rules = ruleRepository.findBySuiteIdAndActiveTrueAndDeletedFalse(
                    execution.getSuite().getId());

            boolean anyFailed = false;
            for (TestRule rule : rules) {
                TestResult result = executeRule(rule, execution);
                resultRepository.save(result);
                if (result.getStatus() != com.abhizero.qualityplatform.enums.ResultStatus.PASS) {
                    anyFailed = true;
                }
            }

            execution.setStatus(anyFailed ? ExecutionStatus.FAILED : ExecutionStatus.PASSED);
        } catch (Throwable t) {
            // Throwable, not Exception: an Error (e.g. a native library failing
            // to load in an engine) must also mark the execution ERROR instead
            // of leaving it stuck in RUNNING forever
            log.error("Execution {} failed with an unexpected error", executionId, t);
            execution.setStatus(ExecutionStatus.ERROR);
        } finally {
            execution.setCompletedAt(OffsetDateTime.now());
            executionRepository.save(execution);
        }
    }

    private TestResult executeRule(TestRule rule, TestExecution execution) {
        try {
            return switch (rule.getRuleType()) {
                case HIGH_LEVEL_RECON -> reconEngine.execute(rule, execution);
                case MULTI_SOURCE_DIFF -> diffEngine.execute(rule, execution);
            };
        } catch (Throwable t) {
            // Engines catch their own exceptions; this guards against Errors
            // (native lib failures etc.) so one broken rule still records an
            // ERROR result and the remaining rules keep running
            log.error("Rule {} crashed", rule.getId(), t);
            TestResult result = new TestResult();
            result.setExecution(execution);
            result.setRule(rule);
            result.setStatus(com.abhizero.qualityplatform.enums.ResultStatus.ERROR);
            result.setErrorMessage(t.toString());
            result.setExecutionTimeMs(0L);
            return result;
        }
    }

    public TestExecution getStatus(UUID executionId) {
        return executionRepository.findById(executionId)
                .orElseThrow(() -> new EntityNotFoundException("Execution not found: " + executionId));
    }

    public List<TestResult> getResults(UUID executionId) {
        return resultRepository.findByExecutionId(executionId);
    }
}
