package com.abhizero.qualityplatform.repository;

import com.abhizero.qualityplatform.entity.TestSuite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TestSuiteRepository extends JpaRepository<TestSuite, UUID> {

    List<TestSuite> findByDeletedFalse();

    Optional<TestSuite> findByIdAndDeletedFalse(UUID id);
}
