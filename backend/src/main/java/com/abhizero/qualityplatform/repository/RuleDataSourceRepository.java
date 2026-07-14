package com.abhizero.qualityplatform.repository;

import com.abhizero.qualityplatform.entity.RuleDataSource;
import com.abhizero.qualityplatform.entity.RuleDataSourceId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface RuleDataSourceRepository extends JpaRepository<RuleDataSource, RuleDataSourceId> {

    @Query("select r from RuleDataSource r join fetch r.dataSource where r.id.ruleId = :ruleId")
    List<RuleDataSource> findByIdRuleId(@Param("ruleId") UUID ruleId);
}
