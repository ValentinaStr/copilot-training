package com.example.currency.provider;

import com.example.currency.domain.ExchangeRate;
import java.util.List;

public interface RateProvider {

    String getName();

    List<ExchangeRate> fetchRates(List<String> currencyCodes);
}
