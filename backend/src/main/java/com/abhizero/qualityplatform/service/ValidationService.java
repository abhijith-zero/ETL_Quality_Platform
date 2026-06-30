package com.abhizero.qualityplatform.service;

import com.abhizero.qualityplatform.entity.TestExecution;
import com.abhizero.qualityplatform.entity.TestResult;
import com.abhizero.qualityplatform.entity.TestRule;
import com.abhizero.qualityplatform.entity.TestSuite;
import com.abhizero.qualityplatform.enums.ExecutionStatus;
import com.abhizero.qualityplatform.enums.RuleType;
import com.abhizero.qualityplatform.repository.TestExecutionRepository;
import com.abhizero.qualityplatform.repository.TestResultRepository;
import com.abhizero.qualityplatform.repository.TestRuleRepository;
import com.abhizero.qualityplatform.repository.TestSuiteRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ValidationService {

    private final TestSuiteRepository suiteRepository;
    private final TestRuleRepository ruleRepository;
    private final TestExecutionRepository executionRepository;
    private final TestResultRepository resultRepository;

    // Called by the controller — creates the execution record and returns immediately
    public TestExecution triggerSuite(UUID suiteId, String triggeredBy) {
        TestSuite suite = suiteRepository.findByIdAndDeletedFalse(suiteId)
                .orElseThrow(() -> new EntityNotFoundException("TestSuite not found: " + suiteId));

        TestExecution execution = new TestExecution();
        execution.setSuite(suite);
        execution.setStatus(ExecutionStatus.PENDING);
        execution.setTriggeredBy(triggeredBy);
        execution = executionRepository.save(execution);

        processAsync(execution.getId());
        return execution;
    }

    // Runs in a background thread — works through each active rule in the suite
    @Async
    public void processAsync(UUID executionId) {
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
        } catch (Exception e) {
            execution.setStatus(ExecutionStatus.ERROR);
        } finally {
            execution.setCompletedAt(OffsetDateTime.now());
            executionRepository.save(execution);
        }
    }

    private TestResult executeRule(TestRule rule, TestExecution execution) {
        // TODO: delegate to ReconEngine or DiffEngine based on rule type
        throw new UnsupportedOperationException("Engine not yet implemented for rule type: " + rule.getRuleType());
    }

    public TestExecution getStatus(UUID executionId) {
        return executionRepository.findById(executionId)
                .orElseThrow(() -> new EntityNotFoundException("Execution not found: " + executionId));
    }

    public List<TestResult> getResults(UUID executionId) {
        return resultRepository.findByExecutionId(executionId);
    }
}
