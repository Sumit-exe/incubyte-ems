package com.acme.ems.startup.seed;

import com.acme.ems.model.SalaryChange;
import com.acme.ems.enums.SalaryReason;
import com.acme.ems.startup.seed.SeedCatalog.Country;
import com.acme.ems.startup.seed.SeedCatalog.Job;
import com.acme.ems.startup.seed.SeedCatalog.Level;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.stream.IntStream;

/**
 * Generates the same people every time for a given date.
 *
 * <p>Most people are paid within 10% of the going rate for their country, job and level. Known
 * groups are planted at fixed positions, so the insights have something to find:
 * 1% are paid far from the rate, 5% have had no change for over 18 months, 4% have left,
 * and 1% have a raise scheduled.
 */
class SeedGenerator {

    private static final long RANDOM_SEED = 20_260_101L;
    private static final int MAX_RAISES = 3;

    private final LocalDate today;

    SeedGenerator(LocalDate today) {
        this.today = today;
    }

    List<SeedEmployee> generate(int count) {
        Random random = new Random(RANDOM_SEED);
        return IntStream.rangeClosed(1, count).mapToObj(number -> employee(number, random)).toList();
    }

    static boolean isPaidFarFromPeers(int number) {
        return number % 100 == 0;
    }

    static boolean isLongUnchanged(int number) {
        return number % 20 == 7;
    }

    static boolean hasLeft(int number) {
        return number % 25 == 3;
    }

    static boolean hasScheduledRaise(int number) {
        return number % 100 == 50;
    }

    private SeedEmployee employee(int number, Random random) {
        Country country = SeedCatalog.country(random);
        Job job = SeedCatalog.job(random);
        Level level = SeedCatalog.level(random);
        String firstName = pick(country.firstNames(), random);
        String lastName = pick(country.lastNames(), random);

        LocalDate lastRaise = isLongUnchanged(number)
                ? today.minusDays(random.nextInt(600, 900))
                : today.minusDays(random.nextInt(0, 330));
        LocalDate hired = isLongUnchanged(number)
                ? lastRaise.minusDays(random.nextInt(0, 2000))
                : today.minusDays(random.nextInt(30, 3650));

        double pay = job.basePay() * level.payFactor() * country.payFactor() * payVariation(number, random);
        List<SalaryChange> salaries = salaries(country, pay, hired, lastRaise, random);

        LocalDate lastChange = salaries.getLast().effectiveDate();
        LocalDate left = null;
        if (hasLeft(number)) {
            left = lastChange.plusDays(random.nextLong(ChronoUnit.DAYS.between(lastChange, today) + 1));
        }
        if (hasScheduledRaise(number)) {
            LocalDate scheduled = today.plusDays(random.nextInt(30, 90));
            salaries.add(change(country, pay * 1.05, scheduled, SalaryReason.MERIT));
        }

        String email = "%s.%s.%d@acme.example".formatted(firstName, lastName, number).toLowerCase(Locale.ROOT);
        return new SeedEmployee(
                "E%05d".formatted(number), firstName + " " + lastName, email, country.code(),
                job.department(), job.title(), level.name(), hired, left, List.copyOf(salaries));
    }

    private static double payVariation(int number, Random random) {
        if (isPaidFarFromPeers(number)) {
            return random.nextBoolean() ? 1.5 : 0.6;
        }
        return random.nextDouble(0.9, 1.1);
    }

    /** Works back from today's pay through yearly raises to the starting salary. */
    private static List<SalaryChange> salaries(
            Country country, double currentPay, LocalDate hired, LocalDate lastRaise, Random random) {
        List<SalaryChange> newestFirst = new ArrayList<>();
        double pay = currentPay;
        LocalDate date = lastRaise;
        while (newestFirst.size() < MAX_RAISES && date.isAfter(hired)) {
            newestFirst.add(change(country, pay, date, raiseReason(random)));
            pay /= random.nextDouble(1.03, 1.10);
            date = date.minusYears(1);
        }
        newestFirst.add(change(country, pay, hired, SalaryReason.HIRE));
        return new ArrayList<>(newestFirst.reversed());
    }

    private static SalaryReason raiseReason(Random random) {
        int roll = random.nextInt(100);
        if (roll < 75) {
            return SalaryReason.MERIT;
        }
        return roll < 90 ? SalaryReason.PROMOTION : SalaryReason.MARKET_ADJUSTMENT;
    }

    private static SalaryChange change(Country country, double pay, LocalDate date, SalaryReason reason) {
        long rounded = Math.round(pay / country.roundTo()) * country.roundTo();
        return new SalaryChange(BigDecimal.valueOf(rounded), country.currency(), date, reason);
    }

    private static String pick(List<String> options, Random random) {
        return options.get(random.nextInt(options.size()));
    }
}
