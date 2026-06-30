package com.abhizero.qualityplatform.repository;

import com.abhizero.qualityplatform.entity.TestRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TestRuleRepository extends JpaRepository<TestRule, UUID> {

    List<TestRule> findBySuiteIdAndDeletedFalse(UUID suiteId);

    List<TestRule> findBySuiteIdAndActiveTrueAndDeletedFalse(UUID suiteId);
}
