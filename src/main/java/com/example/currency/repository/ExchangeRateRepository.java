package com.example.currency.repository;

import com.example.currency.domain.ExchangeRate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ExchangeRateRepository extends JpaRepository<ExchangeRate, Long> {

    List<ExchangeRate> findByBaseCurrencyAndTargetCurrencyOrderByCollectedAtDesc(
            String baseCurrency, String targetCurrency);

    Optional<ExchangeRate> findTopByBaseCurrencyAndTargetCurrencyOrderByCollectedAtDesc(
            String baseCurrency, String targetCurrency);

    List<ExchangeRate> findByBaseCurrencyAndTargetCurrencyAndCollectedAtBetweenOrderByCollectedAtAsc(
            String baseCurrency, String targetCurrency, Instant from, Instant to);
}
