package com.abhizero.qualityplatform.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.util.UUID;

// Composite primary key class for rule_data_sources table: PRIMARY KEY (rule_id, source_alias)
@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class RuleDataSourceId implements Serializable {

    @Column(name = "rule_id")
    private UUID ruleId;

    @Column(name = "source_alias")
    private String sourceAlias;
}
