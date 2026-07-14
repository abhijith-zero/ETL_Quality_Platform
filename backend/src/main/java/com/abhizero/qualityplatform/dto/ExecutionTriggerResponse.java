package com.abhizero.qualityplatform.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.UUID;

@Getter
@AllArgsConstructor
public class ExecutionTriggerResponse {

    @JsonProperty("execution_id")
    private UUID executionId;

    private String status;
}
