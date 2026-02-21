package com.smartzig.minion.exceptions;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * Resposta padronizada de erro (global exception handler).
 */
@Schema(description = "Resposta de erro da API")
public record ErrorResponseVo(
    @Schema(description = "Código de negócio")
    String code,
    @Schema(description = "Mensagem legível")
    String message,
    @Schema(description = "Path do request")
    String path,
    @Schema(description = "Timestamp do erro")
    Instant timestamp
) {}
