package com.example.currency.service;

import com.example.currency.domain.Currency;
import com.example.currency.exception.CurrencyAlreadyExistsException;
import com.example.currency.repository.CurrencyRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CurrencyService {

    private final CurrencyRepository currencyRepository;

    public CurrencyService(CurrencyRepository currencyRepository) {
        this.currencyRepository = currencyRepository;
    }

    @Transactional(readOnly = true)
    public List<Currency> listAll() {
        return currencyRepository.findAll();
    }

    @Transactional
    public Currency addCurrency(String code) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Currency code must not be blank");
        }
        String normalized = code.trim().toUpperCase();
        if (normalized.length() != 3) {
            throw new IllegalArgumentException("Currency code must be 3 letters");
        }
        if (currencyRepository.existsById(normalized)) {
            throw new CurrencyAlreadyExistsException(normalized);
        }
        Currency c = new Currency();
        c.setCode(normalized);
        c.setEnabled(true);
        c.setCreatedAt(Instant.now());
        c.setUpdatedAt(Instant.now());
        currencyRepository.save(c);
        return c;
    }
}
