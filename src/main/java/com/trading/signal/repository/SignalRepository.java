package com.trading.signal.repository;

import com.trading.signal.entity.Signal;
import com.trading.signal.enums.SignalStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SignalRepository extends JpaRepository<Signal, Long> {

    List<Signal> findByStatus(SignalStatus status);
}
