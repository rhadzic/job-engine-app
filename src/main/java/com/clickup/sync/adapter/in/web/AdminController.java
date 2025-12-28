package com.clickup.sync.adapter.in.web;

import com.clickup.sync.application.port.in.BackfillTasksUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

/**
 * REST controller for administrative operations.
 * Includes backfill, monitoring, and operational endpoints.
 */
@RestController
@RequestMapping("/admin")
public class AdminController {

    private static final Logger log = LoggerFactory.getLogger(AdminController.class);

    private final BackfillTasksUseCase backfillTasksUseCase;

    public AdminController(BackfillTasksUseCase backfillTasksUseCase) {
        this.backfillTasksUseCase = backfillTasksUseCase;
    }

    /**
     * Trigger backfill for tasks updated in the last N hours.
     *
     * POST /admin/backfill?workspaceId=wk_123&hoursBack=24&limit=100
     */
    @PostMapping("/backfill")
    public ResponseEntity<Map<String, Object>> triggerBackfill(
        @RequestParam(required = false, defaultValue = "wk_123") String workspaceId,
        @RequestParam(required = false, defaultValue = "24") int hoursBack,
        @RequestParam(required = false, defaultValue = "100") int limit
    ) {
        log.info("🔄 Backfill triggered: workspaceId={}, hoursBack={}, limit={}",
            workspaceId, hoursBack, limit);

        Instant updatedSince = Instant.now().minus(hoursBack, ChronoUnit.HOURS);

        try {
            int syncedCount = backfillTasksUseCase.backfillTasks(workspaceId, updatedSince, limit);

            return ResponseEntity.ok(Map.of(
                "status", "completed",
                "workspaceId", workspaceId,
                "syncedCount", syncedCount,
                "updatedSince", updatedSince.toString(),
                "limit", limit
            ));

        } catch (Exception e) {
            log.error("❌ Backfill failed", e);
            return ResponseEntity.internalServerError().body(Map.of(
                "status", "error",
                "message", e.getMessage()
            ));
        }
    }

    /**
     * Get backfill status.
     *
     * GET /admin/backfill/status
     */
    @GetMapping("/backfill/status")
    public ResponseEntity<BackfillTasksUseCase.BackfillStatus> getBackfillStatus() {
        BackfillTasksUseCase.BackfillStatus status = backfillTasksUseCase.getStatus();
        return ResponseEntity.ok(status);
    }

    /**
     * Health check for admin endpoints.
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of(
            "status", "healthy",
            "service", "admin-api"
        ));
    }
}

