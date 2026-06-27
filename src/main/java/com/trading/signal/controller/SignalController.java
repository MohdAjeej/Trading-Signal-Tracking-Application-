package com.trading.signal.controller;

import com.trading.signal.dto.SignalCreateRequest;
import com.trading.signal.dto.SignalResponse;
import com.trading.signal.dto.SignalStatusResponse;
import com.trading.signal.service.SignalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/signals")
@RequiredArgsConstructor
@Tag(name = "Trading Signals", description = "Manage and track crypto trading signals")
public class SignalController {

    private final SignalService signalService;

    @PostMapping
    @Operation(summary = "Create a new trading signal")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Signal created"),
        @ApiResponse(responseCode = "400", description = "Invalid request")
    })
    public ResponseEntity<SignalResponse> createSignal(@Valid @RequestBody SignalCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(signalService.createSignal(request));
    }

    @GetMapping
    @Operation(summary = "Get all trading signals")
    public ResponseEntity<List<SignalResponse>> getAllSignals() {
        return ResponseEntity.ok(signalService.getAllSignals());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a trading signal by ID")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Signal found"),
        @ApiResponse(responseCode = "404", description = "Signal not found")
    })
    public ResponseEntity<SignalResponse> getSignalById(@PathVariable Long id) {
        return ResponseEntity.ok(signalService.getSignalById(id));
    }

    @GetMapping("/{id}/status")
    @Operation(summary = "Get live status of a signal with current Binance price evaluation")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Status retrieved"),
        @ApiResponse(responseCode = "404", description = "Signal not found"),
        @ApiResponse(responseCode = "503", description = "Binance API unavailable")
    })
    public ResponseEntity<SignalStatusResponse> getSignalStatus(@PathVariable Long id) {
        return ResponseEntity.ok(signalService.getSignalStatus(id));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a trading signal")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Signal deleted"),
        @ApiResponse(responseCode = "404", description = "Signal not found")
    })
    public ResponseEntity<Void> deleteSignal(@PathVariable Long id) {
        signalService.deleteSignal(id);
        return ResponseEntity.noContent().build();
    }
}
