package com.abhizero.qualityplatform.repository;

import com.abhizero.qualityplatform.entity.RuleDataSource;
import com.abhizero.qualityplatform.entity.RuleDataSourceId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface RuleDataSourceRepository extends JpaRepository<RuleDataSource, RuleDataSourceId> {

    List<RuleDataSource> findByIdRuleId(UUID ruleId);
}
