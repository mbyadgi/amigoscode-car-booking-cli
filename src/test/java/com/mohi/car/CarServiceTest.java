package com.mohi.car;

import com.mohi.util.TestDataFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static com.mohi.util.TestDataFactory.buildCarWithId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

@DisplayName("Car Service Tests")
@ExtendWith(MockitoExtension.class)
class CarServiceTest {
    @Mock
    private CarDao carDao;

    @InjectMocks
    private CarService underTest;

    @Test
    @DisplayName("Should return list of cars when records exist")
    void shouldReturnCars_whenCarsExist() {
        // given
        List<Car> expected = Stream.generate(TestDataFactory::buildCar).limit(10).toList();
        given(carDao.getCars()).willReturn(expected);
        // when
        List<Car> actual = underTest.getCars();
        // then
        assertThat(actual).isNotNull().isNotEmpty().isEqualTo(expected);
        then(carDao).should().getCars();
    }

    @Test
    @DisplayName("should return car when a matching ID exists")
    void shouldReturnCar_whenCarExists() {
        // given
        UUID carId = UUID.randomUUID();
        Car expected = buildCarWithId(carId);
        given(carDao.findCarById(carId)).willReturn(Optional.of(expected));
        // when
        Optional<Car> actual = underTest.findCarById(carId);
        // then
        assertThat(actual).isNotEmpty();
        assertThat(actual.get()).isEqualTo(expected);
        then(carDao).should().findCarById(carId);
    }

    @Test
    @DisplayName("should return empty Optional when no car matches the ID")
    void shouldReturnEmpty_whenCarDoesNotExist() {
        // given
        UUID invalidCarId = UUID.randomUUID();
        given(carDao.findCarById(invalidCarId)).willReturn(Optional.empty());
        // when
        Optional<Car> result = underTest.findCarById(invalidCarId);
        // then
        assertThat(result).isEmpty();
        then(carDao).should().findCarById(invalidCarId);
    }
}