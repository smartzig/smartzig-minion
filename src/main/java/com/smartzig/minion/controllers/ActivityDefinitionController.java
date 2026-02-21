package com.smartzig.minion.controllers;

import com.smartzig.minion.services.ActivityDefinitionService;
import com.smartzig.minion.vo.activity.ActivityDefinitionRequestVo;
import com.smartzig.minion.vo.activity.ActivityDefinitionResponseVo;
import com.smartzig.minion.vo.activity.ActivityTypeVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * CRUD de definições de atividade e tipos de resposta (answer_type).
 */
@RestController
@RequestMapping("/api")
@Tag(name = "Activity CRUD", description = "Cadastro, edição e listagem de atividades e tipos")
public class ActivityDefinitionController {

    private final ActivityDefinitionService service;

    public ActivityDefinitionController(ActivityDefinitionService service) {
        this.service = service;
    }

    @GetMapping("/activities/crud")
    @Operation(summary = "Listar atividades (CRUD)", description = "Lista completa para administração")
    public ResponseEntity<List<ActivityDefinitionResponseVo>> listActivities() {
        return ResponseEntity.ok(service.findAllActivities());
    }

    @GetMapping("/activities/crud/{id}")
    @Operation(summary = "Buscar atividade por id")
    public ResponseEntity<ActivityDefinitionResponseVo> getActivity(@PathVariable int id) {
        return ResponseEntity.ok(service.findActivityById(id));
    }

    @PostMapping("/activities/crud")
    @Operation(summary = "Criar atividade")
    public ResponseEntity<ActivityDefinitionResponseVo> createActivity(@Valid @RequestBody ActivityDefinitionRequestVo request) {
        ActivityDefinitionResponseVo created = service.createActivity(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/activities/crud/{id}")
    @Operation(summary = "Atualizar atividade")
    public ResponseEntity<ActivityDefinitionResponseVo> updateActivity(@PathVariable int id,
                                                                         @Valid @RequestBody ActivityDefinitionRequestVo request) {
        return ResponseEntity.ok(service.updateActivity(id, request));
    }

    @DeleteMapping("/activities/crud/{id}")
    @Operation(summary = "Excluir atividade")
    public ResponseEntity<Void> deleteActivity(@PathVariable int id) {
        service.deleteActivity(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/activity-types")
    @Operation(summary = "Listar tipos de atividade")
    public ResponseEntity<List<ActivityTypeVo>> listActivityTypes() {
        return ResponseEntity.ok(service.findAllActivityTypes());
    }

    @GetMapping("/activity-types/{id}")
    @Operation(summary = "Buscar tipo por id")
    public ResponseEntity<ActivityTypeVo> getActivityType(@PathVariable Long id) {
        return ResponseEntity.ok(service.findActivityTypeById(id));
    }

    // Tipos de atividade são cadastrados somente via código (seed); API apenas leitura.
}
