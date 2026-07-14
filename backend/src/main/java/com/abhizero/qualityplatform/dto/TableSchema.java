package com.abhizero.qualityplatform.dto;

import java.util.List;

public record TableSchema(String name, List<ColumnSchema> columns) {

    public record ColumnSchema(String name, String type, boolean numeric) {}
}
