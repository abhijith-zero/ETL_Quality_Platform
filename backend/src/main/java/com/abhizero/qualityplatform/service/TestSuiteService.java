package com.abhizero.qualityplatform.service;

import com.abhizero.qualityplatform.entity.TestSuite;
import com.abhizero.qualityplatform.repository.TestSuiteRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TestSuiteService {

    private final TestSuiteRepository repository;

    public List<TestSuite> findAll() {
        return repository.findByDeletedFalse();
    }

    public TestSuite findById(UUID id) {
        return repository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException("TestSuite not found: " + id));
    }

    public TestSuite create(TestSuite suite) {
        return repository.save(suite);
    }

    public TestSuite update(UUID id, TestSuite updated) {
        TestSuite existing = findById(id);
        existing.setName(updated.getName());
        existing.setDescription(updated.getDescription());
        return repository.save(existing);
    }

    public void delete(UUID id) {
        TestSuite existing = findById(id);
        existing.setDeleted(true);
        repository.save(existing);
    }
}
