package com.mohi.car;

import com.github.javafaker.Faker;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class CarFakerDataAccessService implements CarDao{
    private static final List<Car> cars;

    static {
        Faker faker = new Faker();
        cars = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            cars.add(new Car(UUID.randomUUID(),
                    faker.address().stateAbbr() + faker.random().nextInt(10_000, 100_000),
                    BigDecimal.valueOf(faker.number().randomDouble(2, 50, 200)),
                    Brand.values()[faker.random().nextInt(0, 4)],
                    faker.random().nextBoolean()));
        }
    }

    @Override
    public List<Car> getCars() {
        return cars;
    }

    @Override
    public Optional<Car> findCarById(UUID carId) {
        return cars.stream().filter(car -> carId.equals(car.getId())).findFirst();
    }
}
