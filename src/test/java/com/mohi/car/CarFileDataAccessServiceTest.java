package com.mohi.car;

import com.mohi.exception.CarBookingException;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Car File Data Access Service Tests")
class CarFileDataAccessServiceTest {
    private CarFileDataAccessService underTest;

    @BeforeEach
    void setUp() {
        underTest = new CarFileDataAccessService("cars.csv");
    }

    @Test
    @DisplayName("Should return list of cars when records exist in file")
    void shouldReturnCars_whenCarsExist() {
        // when
        List<Car> result = underTest.getCars();
        // then
        assertThat(result).isNotNull().isNotEmpty().hasSize(10);
        assertThat(result).extracting(Car::getBrand).contains(Brand.values());
    }

    @Test
    @DisplayName("should return car when a matching ID exists")
    void shouldReturnCar_whenCarExists() {
        // given
        UUID carId = UUID.fromString("82be4566-ca7d-4246-a1a8-d515b910d958");
        Car expected = new Car(carId, "DNU246", new BigDecimal("84.66"), Brand.TESLA, false);
        // when
        Optional<Car> actual = underTest.findCarById(carId);
        // then
        assertThat(actual).isNotEmpty();
        assertThat(actual.get()).isEqualTo(expected);
    }

    @Test
    @DisplayName("should return empty Optional when no car matches the ID")
    void shouldReturnEmpty_whenCarDoesNotExist() {
        // given
        UUID invalidCarId = UUID.fromString("a1804d5e-0d36-4a5c-8f7d-9ea101bdd6ce");
        // when
        Optional<Car> result = underTest.findCarById(invalidCarId);
        // then
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("should throw exception when file not found")
    void shouldThrowException_whenFileDoesNotExist() {
        // given
        underTest = new CarFileDataAccessService("noFile.csv");
        // when
        ThrowingCallable result = () -> underTest.getCars();
        // then
        assertThatThrownBy(result)
                .isInstanceOf(CarBookingException.class)
                .hasMessageContaining("Resource not found on classpath: noFile.csv");
    }
}