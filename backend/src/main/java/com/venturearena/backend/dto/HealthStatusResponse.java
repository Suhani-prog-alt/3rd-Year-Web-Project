package com.venturearena.backend.dto;

public record HealthStatusResponse(
        String status,
        String application,
        boolean demoMode,
        boolean aiEngineConnected,
        String aiEngineMode
) {
}
