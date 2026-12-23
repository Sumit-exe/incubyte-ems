package com.acme.ems.startup.seed;

import java.util.List;
import java.util.random.RandomGenerator;

/** The made-up organization that synthetic employees are drawn from. */
final class SeedCatalog {

    /** @param payFactor turns a US dollar salary into typical local pay, in local currency */
    record Country(
            String code, String currency, int weight, double payFactor, int roundTo,
            List<String> firstNames, List<String> lastNames) {
    }

    /** @param basePay typical yearly pay in the US at level L3, in dollars */
    record Job(String department, String title, int weight, int basePay) {
    }

    record Level(String name, int weight, double payFactor) {
    }

    private static final List<String> ENGLISH_FIRST = List.of(
            "Olivia", "James", "Emma", "Liam", "Grace", "Noah", "Ella", "Lucas",
            "Chloe", "Henry", "Ruby", "Oscar", "Alice", "Jack", "Zoe", "Samuel");
    private static final List<String> ENGLISH_LAST = List.of(
            "Smith", "Taylor", "Brown", "Wilson", "Evans", "Walker", "Hall", "Wright",
            "Green", "Baker", "Carter", "Murphy", "Cooper", "Reed", "Bennett", "Foster");

    static final List<Country> COUNTRIES = List.of(
            new Country("US", "USD", 30, 1.0, 100, ENGLISH_FIRST, ENGLISH_LAST),
            new Country("IN", "INR", 25, 25.0, 1000,
                    List.of("Aarav", "Diya", "Vihaan", "Ananya", "Arjun", "Isha", "Kabir", "Meera",
                            "Rohan", "Priya", "Aditya", "Kavya", "Nikhil", "Sneha", "Varun", "Pooja"),
                    List.of("Patel", "Iyer", "Reddy", "Gupta", "Nair", "Mehta", "Joshi", "Das",
                            "Kulkarni", "Rao", "Singh", "Bose", "Menon", "Chopra", "Verma", "Shah")),
            new Country("GB", "GBP", 12, 0.6, 100, ENGLISH_FIRST, ENGLISH_LAST),
            new Country("DE", "EUR", 10, 0.72, 100,
                    List.of("Lena", "Felix", "Mia", "Jonas", "Hannah", "Paul", "Clara", "Max",
                            "Greta", "Emil", "Frieda", "Anton", "Marie", "Moritz", "Ida", "Karl"),
                    List.of("Schmidt", "Weber", "Fischer", "Wagner", "Becker", "Hoffmann", "Koch", "Richter",
                            "Klein", "Wolf", "Neumann", "Braun", "Krause", "Vogel", "Keller", "Lange")),
            new Country("CA", "CAD", 8, 1.05, 100, ENGLISH_FIRST, ENGLISH_LAST),
            new Country("AU", "AUD", 8, 1.2, 100, ENGLISH_FIRST, ENGLISH_LAST),
            new Country("SG", "SGD", 7, 1.05, 100,
                    List.of("Wei", "Hui", "Jun", "Mei", "Kai", "Xin", "Ming", "Li",
                            "Farah", "Hafiz", "Siti", "Amir", "Rajesh", "Deepa", "Rachel", "Daniel"),
                    List.of("Tan", "Lim", "Lee", "Ng", "Wong", "Goh", "Chua", "Koh",
                            "Rahman", "Ismail", "Pillai", "Ho", "Teo", "Ong", "Yeo", "Chan")));

    static final List<Job> JOBS = List.of(
            new Job("Engineering", "Software Engineer", 26, 130_000),
            new Job("Engineering", "QA Engineer", 8, 100_000),
            new Job("Engineering", "DevOps Engineer", 6, 135_000),
            new Job("Product", "Product Manager", 6, 135_000),
            new Job("Product", "Designer", 5, 110_000),
            new Job("Sales", "Account Executive", 13, 95_000),
            new Job("Marketing", "Marketing Specialist", 7, 80_000),
            new Job("Customer Support", "Support Specialist", 14, 60_000),
            new Job("Finance", "Financial Analyst", 5, 90_000),
            new Job("Human Resources", "HR Specialist", 4, 78_000),
            new Job("Operations", "Operations Analyst", 6, 75_000));

    static final List<Level> LEVELS = List.of(
            new Level("L1", 20, 0.6),
            new Level("L2", 30, 0.8),
            new Level("L3", 28, 1.0),
            new Level("L4", 15, 1.3),
            new Level("L5", 7, 1.7));

    static Country country(RandomGenerator random) {
        return pick(COUNTRIES, COUNTRIES.stream().mapToInt(Country::weight).toArray(), random);
    }

    static Job job(RandomGenerator random) {
        return pick(JOBS, JOBS.stream().mapToInt(Job::weight).toArray(), random);
    }

    static Level level(RandomGenerator random) {
        return pick(LEVELS, LEVELS.stream().mapToInt(Level::weight).toArray(), random);
    }

    private static <T> T pick(List<T> options, int[] weights, RandomGenerator random) {
        int total = 0;
        for (int weight : weights) {
            total += weight;
        }
        int remaining = random.nextInt(total);
        int index = 0;
        while (remaining >= weights[index]) {
            remaining -= weights[index++];
        }
        return options.get(index);
    }

    private SeedCatalog() {
    }
}
