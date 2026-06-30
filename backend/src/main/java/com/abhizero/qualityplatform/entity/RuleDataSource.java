package com.abhizero.qualityplatform.entity;

import com.abhizero.qualityplatform.enums.DataSourceRole;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "rule_data_sources")
@Getter
@Setter
@NoArgsConstructor
public class RuleDataSource {

    @EmbeddedId
    private RuleDataSourceId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("ruleId")
    @JoinColumn(name = "rule_id")
    private TestRule rule;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "data_source_id", nullable = false)
    private DataSourceProfile dataSource;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DataSourceRole role;
}
