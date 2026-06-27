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
        Signal signal = Signal.builder()
                .symbol(request.getSymbol().toUpperCase())
                .direction(request.getDirection())
                .entryPrice(request.getEntryPrice())
                .stopLoss(request.getStopLoss())
                .targetPrice(request.getTargetPrice())
                .entryTime(request.getEntryTime())
                .expiryTime(request.getExpiryTime())
                .status(SignalStatus.OPEN)
                .build();

        Signal saved = signalRepository.save(signal);
        log.info("Created signal id={} symbol={} direction={}", saved.getId(), saved.getSymbol(), saved.getDirection());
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
        Signal signal = signalRepository.findById(id)
                .orElseThrow(() -> new SignalNotFoundException(id));
        return toResponse(signal);
    }

    @Transactional
    public SignalStatusResponse getSignalStatus(Long id) {
        Signal signal = signalRepository.findById(id)
                .orElseThrow(() -> new SignalNotFoundException(id));

        BigDecimal currentPrice = binanceService.getCurrentPrice(signal.getSymbol());
        SignalStatus newStatus = evaluationService.evaluateStatus(signal, currentPrice);
        BigDecimal roi = evaluationService.calculateRoi(signal, currentPrice);

        if (newStatus != signal.getStatus()) {
            signal.setStatus(newStatus);
            if (newStatus == SignalStatus.TARGET_HIT || newStatus == SignalStatus.STOPLOSS_HIT) {
                signal.setRealizedRoi(roi);
            }
            signalRepository.save(signal);
            log.info("Signal id={} status changed to {}", id, newStatus);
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
        log.info("Deleted signal id={}", id);
    }

    @Scheduled(cron = "${signal.evaluation.cron}")
    @Transactional
    public void evaluateOpenSignals() {
        List<Signal> openSignals = signalRepository.findByStatus(SignalStatus.OPEN);
        if (openSignals.isEmpty()) return;

        log.debug("Evaluating {} open signals", openSignals.size());

        for (Signal signal : openSignals) {
            try {
                BigDecimal currentPrice = binanceService.getCurrentPrice(signal.getSymbol());
                SignalStatus newStatus = evaluationService.evaluateStatus(signal, currentPrice);

                if (newStatus != SignalStatus.OPEN) {
                    BigDecimal roi = evaluationService.calculateRoi(signal, currentPrice);
                    signal.setStatus(newStatus);
                    if (newStatus == SignalStatus.TARGET_HIT || newStatus == SignalStatus.STOPLOSS_HIT) {
                        signal.setRealizedRoi(roi);
                    }
                    signalRepository.save(signal);
                    log.info("Scheduled: Signal id={} transitioned to {}", signal.getId(), newStatus);
                }
            } catch (Exception ex) {
                log.error("Error evaluating signal id={}: {}", signal.getId(), ex.getMessage());
            }
        }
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
