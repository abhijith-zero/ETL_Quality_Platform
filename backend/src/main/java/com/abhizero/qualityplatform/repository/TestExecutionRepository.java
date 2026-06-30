package com.abhizero.qualityplatform.repository;

import com.abhizero.qualityplatform.entity.TestExecution;
import com.abhizero.qualityplatform.enums.ExecutionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TestExecutionRepository extends JpaRepository<TestExecution, UUID> {

    List<TestExecution> findBySuiteId(UUID suiteId);

    List<TestExecution> findByStatus(ExecutionStatus status);
}
