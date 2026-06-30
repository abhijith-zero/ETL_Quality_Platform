package com.abhizero.qualityplatform.repository;

import com.abhizero.qualityplatform.entity.TestResult;
import com.abhizero.qualityplatform.enums.ResultStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TestResultRepository extends JpaRepository<TestResult, UUID> {

    List<TestResult> findByExecutionId(UUID executionId);

    List<TestResult> findByExecutionIdAndStatus(UUID executionId, ResultStatus status);
}
