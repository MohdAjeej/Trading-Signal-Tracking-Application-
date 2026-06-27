CREATE TABLE IF NOT EXISTS signals (
    id            BIGSERIAL PRIMARY KEY,
    symbol        VARCHAR(20)    NOT NULL,
    direction     VARCHAR(10)    NOT NULL CHECK (direction IN ('BUY', 'SELL')),
    entry_price   NUMERIC(20, 8) NOT NULL CHECK (entry_price > 0),
    stop_loss     NUMERIC(20, 8) NOT NULL CHECK (stop_loss > 0),
    target_price  NUMERIC(20, 8) NOT NULL CHECK (target_price > 0),
    entry_time    TIMESTAMP      NOT NULL,
    expiry_time   TIMESTAMP      NOT NULL,
    created_at    TIMESTAMP      NOT NULL DEFAULT NOW(),
    status        VARCHAR(20)    NOT NULL DEFAULT 'OPEN'
                  CHECK (status IN ('OPEN', 'TARGET_HIT', 'STOPLOSS_HIT', 'EXPIRED')),
    realized_roi  NUMERIC(10, 2)
);

CREATE INDEX idx_signals_status ON signals(status);
CREATE INDEX idx_signals_symbol ON signals(symbol);
