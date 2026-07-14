package com.abhizero.qualityplatform.repository;

import com.abhizero.qualityplatform.entity.TestResult;
import com.abhizero.qualityplatform.enums.ResultStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TestResultRepository extends JpaRepository<TestResult, UUID> {

    @Query("select r from TestResult r join fetch r.rule where r.execution.id = :executionId")
    List<TestResult> findByExecutionId(@Param("executionId") UUID executionId);

    List<TestResult> findByExecutionIdAndStatus(UUID executionId, ResultStatus status);
}
