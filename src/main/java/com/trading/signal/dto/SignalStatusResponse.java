package com.trading.signal.dto;

import com.trading.signal.enums.SignalStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class SignalStatusResponse {
    private Long signalId;
    private SignalStatus status;
    private BigDecimal currentPrice;
    private BigDecimal realizedRoi;
}
