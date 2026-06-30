package com.abhizero.qualityplatform.service;

import com.abhizero.qualityplatform.entity.TestRule;
import com.abhizero.qualityplatform.entity.TestSuite;
import com.abhizero.qualityplatform.repository.TestRuleRepository;
import com.abhizero.qualityplatform.repository.TestSuiteRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TestRuleService {

    private final TestRuleRepository ruleRepository;
    private final TestSuiteRepository suiteRepository;

    public List<TestRule> findBySuite(UUID suiteId) {
        return ruleRepository.findBySuiteIdAndDeletedFalse(suiteId);
    }

    public TestRule findById(UUID id) {
        return ruleRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("TestRule not found: " + id));
    }

    public TestRule create(UUID suiteId, TestRule rule) {
        TestSuite suite = suiteRepository.findByIdAndDeletedFalse(suiteId)
                .orElseThrow(() -> new EntityNotFoundException("TestSuite not found: " + suiteId));
        rule.setSuite(suite);
        return ruleRepository.save(rule);
    }

    public TestRule update(UUID id, TestRule updated) {
        TestRule existing = findById(id);
        existing.setName(updated.getName());
        existing.setRuleType(updated.getRuleType());
        existing.setConfiguration(updated.getConfiguration());
        existing.setActive(updated.isActive());
        return ruleRepository.save(existing);
    }

    public void delete(UUID id) {
        TestRule existing = findById(id);
        existing.setDeleted(true);
        ruleRepository.save(existing);
    }
}
