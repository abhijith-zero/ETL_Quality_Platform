package com.abhizero.qualityplatform.dto;

import com.abhizero.qualityplatform.enums.DataSourceRole;

import java.util.UUID;

public record RuleDataSourceRequest(String sourceAlias, UUID dataSourceId, DataSourceRole role) {
}
