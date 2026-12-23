package com.acme.ems.model;

import java.util.List;

/** The fixed choices offered in forms and filters, and accepted by the API. */
public record ReferenceData(List<Country> countries, List<String> currencies,
                            List<String> departments, List<String> levels) {

    /** @param currency suggested when hiring there; another supported currency may be chosen */
    public record Country(String code, String name, String currency) {
    }

    public static final ReferenceData ALL = new ReferenceData(
            List.of(
                    new Country("AU", "Australia", "AUD"),
                    new Country("CA", "Canada", "CAD"),
                    new Country("DE", "Germany", "EUR"),
                    new Country("IN", "India", "INR"),
                    new Country("SG", "Singapore", "SGD"),
                    new Country("GB", "United Kingdom", "GBP"),
                    new Country("US", "United States", "USD")),
            List.of("AUD", "CAD", "EUR", "GBP", "INR", "SGD", "USD"),
            List.of("Customer Support", "Engineering", "Finance", "Human Resources",
                    "Marketing", "Operations", "Product", "Sales"),
            List.of("L1", "L2", "L3", "L4", "L5"));

    /** The code itself when it is not one of ours. */
    public String countryName(String code) {
        return countries.stream()
                .filter(country -> country.code().equals(code))
                .map(Country::name)
                .findFirst()
                .orElse(code);
    }

    public boolean hasCountry(String code) {
        return countries.stream().anyMatch(country -> country.code().equals(code));
    }
}
