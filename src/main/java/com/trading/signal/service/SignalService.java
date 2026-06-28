package com.trading.signal.service;

import com.trading.signal.dto.SignalCreateRequest;
import com.trading.signal.dto.SignalResponse;
import com.trading.signal.dto.SignalStatusResponse;
import com.trading.signal.entity.Signal;
import com.trading.signal.enums.SignalStatus;
import com.trading.signal.exception.SignalNotFoundException;
import com.trading.signal.repository.SignalRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class SignalService {

    private final SignalRepository signalRepository;
    private final BinanceService binanceService;
    private final SignalEvaluationService evaluationService;

    @Transactional
    public SignalResponse createSignal(SignalCreateRequest request) {
        var signal = Signal.builder()
                .symbol(request.getSymbol().toUpperCase())
                .direction(request.getDirection())
                .entryPrice(request.getEntryPrice())
                .stopLoss(request.getStopLoss())
                .targetPrice(request.getTargetPrice())
                .entryTime(request.getEntryTime())
                .expiryTime(request.getExpiryTime())
                .status(SignalStatus.OPEN)
                .build();

        var saved = signalRepository.save(signal);
        log.info("Created signal [id={}, symbol={}, direction={}]", saved.getId(), saved.getSymbol(), saved.getDirection());
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<SignalResponse> getAllSignals() {
        return signalRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public SignalResponse getSignalById(Long id) {
        var signal = findOrThrow(id);
        return toResponse(signal);
    }

    @Transactional
    public SignalStatusResponse getSignalStatus(Long id) {
        var signal = findOrThrow(id);

        var currentPrice = binanceService.getCurrentPrice(signal.getSymbol());
        var newStatus    = evaluationService.evaluateStatus(signal, currentPrice);
        var roi          = evaluationService.calculateRoi(signal, currentPrice);

        if (newStatus != signal.getStatus()) {
            persistStatusChange(signal, newStatus, roi);
        }

        return SignalStatusResponse.builder()
                .signalId(id)
                .status(newStatus)
                .currentPrice(currentPrice)
                .realizedRoi(roi)
                .build();
    }

    @Transactional
    public void deleteSignal(Long id) {
        if (!signalRepository.existsById(id)) {
            throw new SignalNotFoundException(id);
        }
        signalRepository.deleteById(id);
        log.info("Deleted signal [id={}]", id);
    }

    // Runs every 30 seconds to auto-close signals that have hit their levels or expired
    @Scheduled(cron = "${signal.evaluation.cron}")
    @Transactional
    public void evaluateOpenSignals() {
        var openSignals = signalRepository.findByStatus(SignalStatus.OPEN);
        if (openSignals.isEmpty()) return;

        log.debug("Background evaluation — checking {} open signal(s)", openSignals.size());

        for (var signal : openSignals) {
            try {
                var price     = binanceService.getCurrentPrice(signal.getSymbol());
                var newStatus = evaluationService.evaluateStatus(signal, price);

                if (newStatus != SignalStatus.OPEN) {
                    var roi = evaluationService.calculateRoi(signal, price);
                    persistStatusChange(signal, newStatus, roi);
                }
            } catch (Exception ex) {
                log.warn("Could not evaluate signal [id={}]: {}", signal.getId(), ex.getMessage());
            }
        }
    }

    // ---- helpers ----

    private Signal findOrThrow(Long id) {
        return signalRepository.findById(id)
                .orElseThrow(() -> new SignalNotFoundException(id));
    }

    private void persistStatusChange(Signal signal, SignalStatus newStatus, BigDecimal roi) {
        signal.setStatus(newStatus);

        // Only lock in the ROI when the signal actually closed on a price level
        boolean closedOnLevel = newStatus == SignalStatus.TARGET_HIT
                             || newStatus == SignalStatus.STOPLOSS_HIT;
        if (closedOnLevel) {
            signal.setRealizedRoi(roi);
        }

        signalRepository.save(signal);
        log.info("Signal [id={}] transitioned → {}", signal.getId(), newStatus);
    }

    private SignalResponse toResponse(Signal signal) {
        return SignalResponse.builder()
                .id(signal.getId())
                .symbol(signal.getSymbol())
                .direction(signal.getDirection())
                .entryPrice(signal.getEntryPrice())
                .stopLoss(signal.getStopLoss())
                .targetPrice(signal.getTargetPrice())
                .entryTime(signal.getEntryTime())
                .expiryTime(signal.getExpiryTime())
                .createdAt(signal.getCreatedAt())
                .status(signal.getStatus())
                .realizedRoi(signal.getRealizedRoi())
                .build();
    }
}
