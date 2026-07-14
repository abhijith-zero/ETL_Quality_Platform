package com.abhizero.qualityplatform.service;

import com.abhizero.qualityplatform.dto.RuleDataSourceRequest;
import com.abhizero.qualityplatform.entity.DataSourceProfile;
import com.abhizero.qualityplatform.entity.RuleDataSource;
import com.abhizero.qualityplatform.entity.RuleDataSourceId;
import com.abhizero.qualityplatform.entity.TestRule;
import com.abhizero.qualityplatform.entity.TestSuite;
import com.abhizero.qualityplatform.repository.DataSourceProfileRepository;
import com.abhizero.qualityplatform.repository.RuleDataSourceRepository;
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
    private final RuleDataSourceRepository ruleDataSourceRepository;
    private final DataSourceProfileRepository dataSourceProfileRepository;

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

    public List<RuleDataSource> findDataSources(UUID ruleId) {
        return ruleDataSourceRepository.findByIdRuleId(ruleId);
    }

    public RuleDataSource assignDataSource(UUID ruleId, RuleDataSourceRequest request) {
        TestRule rule = findById(ruleId);
        DataSourceProfile dataSource = dataSourceProfileRepository.findByIdAndDeletedFalse(request.dataSourceId())
                .orElseThrow(() -> new EntityNotFoundException("DataSource not found: " + request.dataSourceId()));

        RuleDataSource ruleDataSource = new RuleDataSource();
        ruleDataSource.setId(new RuleDataSourceId(ruleId, request.sourceAlias()));
        ruleDataSource.setRule(rule);
        ruleDataSource.setDataSource(dataSource);
        ruleDataSource.setRole(request.role());
        return ruleDataSourceRepository.save(ruleDataSource);
    }

    public void removeDataSource(UUID ruleId, String sourceAlias) {
        ruleDataSourceRepository.deleteById(new RuleDataSourceId(ruleId, sourceAlias));
    }
}
