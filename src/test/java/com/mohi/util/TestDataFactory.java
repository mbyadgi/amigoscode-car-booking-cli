package com.mohi.util;

import com.github.javafaker.Faker;
import com.mohi.booking.BookingStatus;
import com.mohi.booking.CarBooking;
import com.mohi.car.Brand;
import com.mohi.car.Car;
import com.mohi.user.User;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

public final class TestDataFactory {
    private static final Faker faker = new Faker();

    private TestDataFactory() {}

    public static User buildUser() {
        return buildUserWithId(UUID.randomUUID());
    }

    public static User buildUserWithId(UUID userId) {
        return new User(userId, faker.name().fullName());
    }

    public static Car buildCar(){
        return buildCarWithId(UUID.randomUUID());
    }

    public static Car buildCarWithId(UUID carId) {
        return buildCarWithIdAndIsElectric(carId, faker.random().nextBoolean());
    }

    public static Car buildCarWithIdAndIsElectric(UUID carId, boolean isElectric) {
        return new Car(carId,
                faker.address().stateAbbr() + faker.random().nextInt(10_000, 100_000),
                BigDecimal.valueOf(faker.number().randomDouble(2, 50, 200)),
                Brand.values()[faker.random().nextInt(0, 4)],
                isElectric);
    }

    public static CarBooking buildCarBooking() {
        User user = buildUser();
        Car car = buildCar();
        LocalDate startDate = LocalDate.now();
        LocalDate endDate = startDate.plusDays(2);
        return buildCarBookingWithUserCarAndDates(user, car, startDate, endDate);
    }

    public static CarBooking buildCarBookingWithUserCarAndDates(User user, Car car, LocalDate startDate, LocalDate endDate) {
        BigDecimal price = car.getRentalPricePerDay().multiply(BigDecimal.valueOf(ChronoUnit.DAYS.between(startDate, endDate)));
        LocalDateTime bookedAt = LocalDateTime.now();
        return new CarBooking(UUID.randomUUID(), user, car, startDate, endDate, price, BookingStatus.ACTIVE, bookedAt);
    }
}
