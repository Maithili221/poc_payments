package com.bank.common.util;

import org.apache.commons.validator.routines.ISBNValidator;
import org.apache.commons.validator.routines.RegexValidator;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

public final class ValidationUtil {

    private static final Set<String> ISO_COUNTRIES = new HashSet<>(Arrays.asList(Locale.getISOCountries()));

    private static final Set<String> ISO_CURRENCIES;

    static {
        Set<String> currencies = new HashSet<>();
        for (java.util.Currency currency : java.util.Currency.getAvailableCurrencies()) {
            currencies.add(currency.getCurrencyCode());
        }
        ISO_CURRENCIES = currencies;
    }

    private ValidationUtil() {
        // Utility class
    }

    public static boolean isValidUUID(String uuid) {
        if (uuid == null) {
            return false;
        }
        try {
            UUID.fromString(uuid);
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    public static boolean isValidISOCountryCode(String countryCode) {
        if (countryCode == null || countryCode.length() != 3) {
            return false;
        }
        // ISO alpha-3 codes are not directly provided by Locale
        // So we check with a fixed set of alpha-3 country codes
        // We'll use built-in Locale ISO3 codes for validation
        try {
            Locale locale = new Locale("", countryCode);
            String iso3 = locale.getISO3Country();
            return iso3 != null && iso3.equalsIgnoreCase(countryCode);
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean isValidISOCurrencyCode(String currencyCode) {
        if (currencyCode == null || currencyCode.length() != 3) {
            return false;
        }
        return ISO_CURRENCIES.contains(currencyCode.toUpperCase());
    }

}
