package com.smartzig.minion.config.activity;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Wrapper do JSON de atividades: { "activities": [ ... ] }.
 */
public record ActivitiesConfigDto(
        @JsonProperty("activities") List<ActivityJsonDto> activities
) {
    public ActivitiesConfigDto {
        if (activities == null) activities = List.of();
    }
}
