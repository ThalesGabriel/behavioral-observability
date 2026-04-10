package io.behavioral.mvp.controller;

import io.behavioral.mvp.domain.BehavioralEvent;
import io.behavioral.mvp.service.EventIngestionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/events")
public class EventController {

    private final EventIngestionService service;

    public EventController(EventIngestionService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<Void> ingest(@RequestBody BehavioralEvent event) {
        service.ingest(event);
        return ResponseEntity.accepted().build();
    }

    @GetMapping("/state")
    public ResponseEntity<?> state(
            @RequestParam String workflow,
            @RequestParam String metric,
            @RequestParam String version
    ) {
        return service.currentState(workflow, metric, version)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.noContent().build());
    }
}
