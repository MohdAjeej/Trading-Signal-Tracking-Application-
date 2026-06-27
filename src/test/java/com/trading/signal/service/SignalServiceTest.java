package com.trading.signal.service;

import com.trading.signal.dto.SignalCreateRequest;
import com.trading.signal.dto.SignalResponse;
import com.trading.signal.dto.SignalStatusResponse;
import com.trading.signal.entity.Signal;
import com.trading.signal.enums.Direction;
import com.trading.signal.enums.SignalStatus;
import com.trading.signal.exception.SignalNotFoundException;
import com.trading.signal.repository.SignalRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SignalServiceTest {

    @Mock
    private SignalRepository signalRepository;

    @Mock
    private BinanceService binanceService;

    @Mock
    private SignalEvaluationService evaluationService;

    @InjectMocks
    private SignalService signalService;

    @Test
    void createSignal_savesAndReturnsResponse() {
        SignalCreateRequest request = buildCreateRequest();
        Signal saved = buildSignal(1L, SignalStatus.OPEN);

        when(signalRepository.save(any(Signal.class))).thenReturn(saved);

        SignalResponse response = signalService.createSignal(request);

        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getSymbol()).isEqualTo("BTCUSDT");
        assertThat(response.getStatus()).isEqualTo(SignalStatus.OPEN);
        verify(signalRepository).save(any(Signal.class));
    }

    @Test
    void createSignal_uppercasesSymbol() {
        SignalCreateRequest request = buildCreateRequest();
        request.setSymbol("btcusdt");
        Signal saved = buildSignal(1L, SignalStatus.OPEN);
        when(signalRepository.save(any(Signal.class))).thenReturn(saved);

        signalService.createSignal(request);

        verify(signalRepository).save(argThat(s -> "BTCUSDT".equals(s.getSymbol())));
    }

    @Test
    void getAllSignals_returnsAll() {
        when(signalRepository.findAll()).thenReturn(List.of(buildSignal(1L, SignalStatus.OPEN), buildSignal(2L, SignalStatus.EXPIRED)));

        List<SignalResponse> responses = signalService.getAllSignals();

        assertThat(responses).hasSize(2);
    }

    @Test
    void getSignalById_returnsSignal_whenFound() {
        when(signalRepository.findById(1L)).thenReturn(Optional.of(buildSignal(1L, SignalStatus.OPEN)));

        SignalResponse response = signalService.getSignalById(1L);

        assertThat(response.getId()).isEqualTo(1L);
    }

    @Test
    void getSignalById_throws_whenNotFound() {
        when(signalRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> signalService.getSignalById(99L))
                .isInstanceOf(SignalNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void getSignalStatus_updatesStatus_whenChanged() {
        Signal signal = buildSignal(1L, SignalStatus.OPEN);
        when(signalRepository.findById(1L)).thenReturn(Optional.of(signal));
        when(binanceService.getCurrentPrice("BTCUSDT")).thenReturn(BigDecimal.valueOf(70000));
        when(evaluationService.evaluateStatus(signal, BigDecimal.valueOf(70000))).thenReturn(SignalStatus.TARGET_HIT);
        when(evaluationService.calculateRoi(signal, BigDecimal.valueOf(70000))).thenReturn(BigDecimal.valueOf(5.00));
        when(signalRepository.save(any())).thenReturn(signal);

        SignalStatusResponse response = signalService.getSignalStatus(1L);

        assertThat(response.getStatus()).isEqualTo(SignalStatus.TARGET_HIT);
        verify(signalRepository).save(signal);
    }

    @Test
    void getSignalStatus_doesNotSave_whenStatusUnchanged() {
        Signal signal = buildSignal(1L, SignalStatus.OPEN);
        when(signalRepository.findById(1L)).thenReturn(Optional.of(signal));
        when(binanceService.getCurrentPrice("BTCUSDT")).thenReturn(BigDecimal.valueOf(65000));
        when(evaluationService.evaluateStatus(signal, BigDecimal.valueOf(65000))).thenReturn(SignalStatus.OPEN);
        when(evaluationService.calculateRoi(any(), any())).thenReturn(BigDecimal.ZERO);

        signalService.getSignalStatus(1L);

        verify(signalRepository, never()).save(any());
    }

    @Test
    void deleteSignal_deletesSuccessfully_whenExists() {
        when(signalRepository.existsById(1L)).thenReturn(true);

        signalService.deleteSignal(1L);

        verify(signalRepository).deleteById(1L);
    }

    @Test
    void deleteSignal_throws_whenNotFound() {
        when(signalRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> signalService.deleteSignal(99L))
                .isInstanceOf(SignalNotFoundException.class);
    }

    // ---- Helpers ----

    private SignalCreateRequest buildCreateRequest() {
        SignalCreateRequest req = new SignalCreateRequest();
        req.setSymbol("BTCUSDT");
        req.setDirection(Direction.BUY);
        req.setEntryPrice(BigDecimal.valueOf(65000));
        req.setStopLoss(BigDecimal.valueOf(63000));
        req.setTargetPrice(BigDecimal.valueOf(70000));
        req.setEntryTime(LocalDateTime.now().minusMinutes(10));
        req.setExpiryTime(LocalDateTime.now().plusHours(24));
        return req;
    }

    private Signal buildSignal(Long id, SignalStatus status) {
        return Signal.builder()
                .id(id)
                .symbol("BTCUSDT")
                .direction(Direction.BUY)
                .entryPrice(BigDecimal.valueOf(65000))
                .stopLoss(BigDecimal.valueOf(63000))
                .targetPrice(BigDecimal.valueOf(70000))
                .entryTime(LocalDateTime.now().minusMinutes(10))
                .expiryTime(LocalDateTime.now().plusHours(24))
                .createdAt(LocalDateTime.now())
                .status(status)
                .build();
    }
}
