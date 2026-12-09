package com.mohi.booking;

import com.mohi.car.Car;
import com.mohi.car.CarService;
import com.mohi.exception.CarBookingException;
import com.mohi.user.User;
import com.mohi.user.UserService;
import com.mohi.util.TestDataFactory;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static com.mohi.util.TestDataFactory.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

@DisplayName("Car Booking Service Tests")
@ExtendWith(MockitoExtension.class)
class CarBookingServiceTest {
    @Mock
    private UserService userService;
    @Mock
    private CarService carService;
    @Mock
    private CarBookingDao carBookingDao;

    @InjectMocks
    private CarBookingService underTest;

    @Test
    @DisplayName("should return empty list when no car bookings have been done")
    void shouldReturnEmptyList_whenCarBookingsDoesNotExist() {
        // given
        given(carBookingDao.getCarBookings()).willReturn(Collections.emptyList());
        // when
        List<CarBooking> result = underTest.getCarBookings();
        // then
        assertThat(result).isEmpty();
        then(carBookingDao).should().getCarBookings();
    }

    @Test
    @DisplayName("should retrieve all car bookings when bookings exist")
    void shouldRetrieveAllCarBookings_whenBookingsExist() {
        // given
        int expectedNumberOfBookings = 3;
        List<CarBooking> expected = Stream.generate(TestDataFactory::buildCarBooking).limit(expectedNumberOfBookings).toList();
        given(carBookingDao.getCarBookings()).willReturn(expected);
        // when
        List<CarBooking> actual = underTest.getCarBookings();
        // then
        assertThat(actual)
                .isNotNull()
                .isNotEmpty()
                .hasSize(expectedNumberOfBookings)
                .isEqualTo(expected);
        then(carBookingDao).should().getCarBookings();
    }

    @Test
    @DisplayName("should book car when valid data is provided")
    void shouldBookCar_whenValidDataIsProvided() {
        // given
        UUID userId = UUID.randomUUID();
        UUID carId = UUID.randomUUID();
        User user = buildUserWithId(userId);
        Car car = buildCarWithId(carId);
        LocalDate startDate = LocalDate.now();
        LocalDate endDate = startDate.plusDays(2);
        CarBooking expected = buildCarBookingWithUserCarAndDates(user, car, startDate, endDate);
        given(userService.findUserById(userId)).willReturn(Optional.of(user));
        given(carService.findCarById(carId)).willReturn(Optional.of(car));
        given(carBookingDao.getCarBookings()).willReturn(Collections.emptyList());
        given(carBookingDao.saveCarBooking(any())).willReturn(expected);
        // when
        CarBooking actual = underTest.bookCar(userId, carId, startDate, endDate);
        // then
        ArgumentCaptor<CarBooking> bookingCaptor = ArgumentCaptor.forClass(CarBooking.class);
        then(carBookingDao).should().saveCarBooking(bookingCaptor.capture());
        CarBooking savedBooking = bookingCaptor.getValue();
        assertThat(savedBooking).isNotNull();
        assertThat(savedBooking.getUser()).isNotNull().isEqualTo(expected.getUser());
        assertThat(savedBooking.getCar()).isNotNull().isEqualTo(expected.getCar());
        assertThat(savedBooking.getStartDate()).isNotNull().isEqualTo(expected.getStartDate());
        assertThat(savedBooking.getEndDate()).isNotNull().isEqualTo(expected.getEndDate());
        assertThat(savedBooking.getPrice()).isNotNull().isEqualTo(expected.getPrice());
        assertThat(savedBooking.getBookingStatus()).isNotNull().isEqualTo(BookingStatus.ACTIVE);
        assertThat(savedBooking.getBookedAt()).isNotNull();
        assertThat(actual).isNotNull().isEqualTo(expected);
        then(userService).should().findUserById(userId);
        then(carService).should().findCarById(carId);
        then(carBookingDao).should().getCarBookings();
    }

    @Test
    @DisplayName("should throw exception while booking car when user not found")
    void shouldThrowWhileBookingCar_whenUserNotFound() {
        // given
        UUID userId = UUID.randomUUID();
        UUID carId = UUID.randomUUID();
        LocalDate startDate = LocalDate.now();
        LocalDate endDate = startDate.plusDays(2);
        given(userService.findUserById(userId)).willReturn(Optional.empty());
        // when
        ThrowingCallable result = () -> underTest.bookCar(userId, carId, startDate, endDate);
        // then
        assertThatThrownBy(result)
                .isInstanceOf(CarBookingException.class)
                .hasMessageContaining("No User found with ID:");
        then(userService).should().findUserById(userId);
        then(carService).shouldHaveNoInteractions();
        then(carBookingDao).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("should throw exception while booking car when car not found")
    void shouldThrowWhileBookingCar_whenCarNotFound() {
        // given
        UUID userId = UUID.randomUUID();
        User user = buildUserWithId(userId);
        UUID carId = UUID.randomUUID();
        LocalDate startDate = LocalDate.now();
        LocalDate endDate = startDate.plusDays(2);
        given(userService.findUserById(userId)).willReturn(Optional.of(user));
        given(carService.findCarById(carId)).willReturn(Optional.empty());
        // when
        ThrowingCallable result = () -> underTest.bookCar(userId, carId, startDate, endDate);
        // then
        assertThatThrownBy(result)
                .isInstanceOf(CarBookingException.class)
                .hasMessageContaining("No Car found with ID:");
        then(userService).should().findUserById(userId);
        then(carService).should().findCarById(carId);
        then(carBookingDao).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("should throw exception while booking car when start date is in past")
    void shouldThrowWhileBookingCar_whenStartDateIsInPast() {
        // given
        UUID userId = UUID.randomUUID();
        User user = buildUserWithId(userId);
        UUID carId = UUID.randomUUID();
        Car car = buildCarWithId(carId);
        LocalDate startDate = LocalDate.now().minusDays(2);
        LocalDate endDate = startDate.plusDays(2);
        given(userService.findUserById(userId)).willReturn(Optional.of(user));
        given(carService.findCarById(carId)).willReturn(Optional.of(car));
        // when
        ThrowingCallable result = () -> underTest.bookCar(userId, carId, startDate, endDate);
        // then
        assertThatThrownBy(result)
                .isInstanceOf(CarBookingException.class)
                .hasMessageContaining("start date cannot be in past");
        then(userService).should().findUserById(userId);
        then(carService).should().findCarById(carId);
        then(carBookingDao).shouldHaveNoInteractions();
    }

    @ParameterizedTest
    @MethodSource("provideDates")
    @DisplayName("should throw exception while booking car when end date is equal to or before start date")
    void shouldThrowWhileBookingCar_whenEndDateIsEqualToOrBeforeStartDate(LocalDate startDate, LocalDate endDate) {
        // given
        UUID userId = UUID.randomUUID();
        User user = buildUserWithId(userId);
        UUID carId = UUID.randomUUID();
        Car car = buildCarWithId(carId);
        given(userService.findUserById(userId)).willReturn(Optional.of(user));
        given(carService.findCarById(carId)).willReturn(Optional.of(car));
        // when
        ThrowingCallable result = () -> underTest.bookCar(userId, carId, startDate, endDate);
        // then
        assertThatThrownBy(result)
                .isInstanceOf(CarBookingException.class)
                .hasMessageContaining("end date must be after start date");
        then(userService).should().findUserById(userId);
        then(carService).should().findCarById(carId);
        then(carBookingDao).shouldHaveNoInteractions();
    }

    private static Stream<Arguments> provideDates() {
        return Stream.of(
                Arguments.of(LocalDate.now(), LocalDate.now()),
                Arguments.of(LocalDate.now(), LocalDate.now().minusDays(2))
        );
    }

    @Test
    @DisplayName("should throw exception while booking car when car is already booked")
    void shouldThrowWhileBookingCar_whenCarIsAlreadyBooked() {
        // given
        UUID userId = UUID.randomUUID();
        UUID carId = UUID.randomUUID();
        User user = buildUserWithId(userId);
        Car car = buildCarWithId(carId);
        LocalDate startDate = LocalDate.now();
        LocalDate endDate = startDate.plusDays(2);
        CarBooking carBooking = buildCarBookingWithUserCarAndDates(user, car, startDate, endDate);
        given(userService.findUserById(userId)).willReturn(Optional.of(user));
        given(carService.findCarById(carId)).willReturn(Optional.of(car));
        given(carBookingDao.getCarBookings()).willReturn(List.of(carBooking));
        // when
        ThrowingCallable result = () -> underTest.bookCar(userId, carId, startDate, endDate);
        // then
        assertThatThrownBy(result)
                .isInstanceOf(CarBookingException.class)
                .hasMessageContaining("The Car is not available. Delete the booking with this car to make it available.");
        then(userService).should().findUserById(userId);
        then(carService).should().findCarById(carId);
        then(carBookingDao).should().getCarBookings();
        then(carBookingDao).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("should cancel car booking when booking is cancelled")
    void shouldCancelCarBooking_whenBookingIsCancelled() {
        // given
        CarBooking expected = buildCarBooking();
        UUID carBookingId = expected.getId();
        given(carBookingDao.findCarBookingById(carBookingId)).willReturn(Optional.of(expected));
        given(carBookingDao.cancelCarBooking(carBookingId)).willAnswer(i -> {
            expected.setBookingStatus(BookingStatus.CANCELLED);
            return expected;
        });
        // when
        CarBooking actual = underTest.cancelCarBooking(carBookingId);
        // then
        assertThat(actual).isNotNull().isEqualTo(expected);
        assertThat(actual.getBookingStatus()).isEqualTo(BookingStatus.CANCELLED);
        then(carBookingDao).should().findCarBookingById(any());
        then(carBookingDao).should().cancelCarBooking(carBookingId);
    }

    @Test
    @DisplayName("should throw exception while cancelling booking when booking is not found")
    void shouldThrowWhileCancellingBooking_whenBookingIsNotFound() {
        // given
        UUID carBookingId = UUID.randomUUID();
        given(carBookingDao.findCarBookingById(carBookingId)).willReturn(Optional.empty());
        // when
        ThrowingCallable result = () -> underTest.cancelCarBooking(carBookingId);
        // then
        assertThatThrownBy(result)
                .isInstanceOf(CarBookingException.class)
                .hasMessageContaining("No booking found for ID:");
        then(carBookingDao).should().findCarBookingById(carBookingId);
        then(carBookingDao).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("should throw exception while cancelling booking when booking is already cancelled")
    void shouldThrowWhileCancellingBooking_whenBookingIsAlreadyCancelled() {
        // given
        CarBooking carBooking = buildCarBooking();
        carBooking.setBookingStatus(BookingStatus.CANCELLED);
        UUID carBookingId = carBooking.getId();
        given(carBookingDao.findCarBookingById(carBookingId)).willReturn(Optional.of(carBooking));
        // when
        ThrowingCallable result = () -> underTest.cancelCarBooking(carBookingId);
        // then
        assertThatThrownBy(result)
                .isInstanceOf(CarBookingException.class)
                .hasMessageContaining("Booking is already Cancelled");
        then(carBookingDao).should().findCarBookingById(carBookingId);
        then(carBookingDao).shouldHaveNoMoreInteractions();
    }

    @Test
    @DisplayName("should return list of cars booked by user when bookings exist")
    void shouldReturnListOfCarsBookedByUser_whenBookingsExist() {
        // given
        UUID userId = UUID.randomUUID();
        User user = buildUserWithId(userId);
        given(userService.findUserById(userId)).willReturn(Optional.of(user));
        List<Car> expected = Stream.generate(TestDataFactory::buildCar).limit(2).toList();
        LocalDate startDate = LocalDate.now().plusDays(1);
        LocalDate endDate = startDate.plusDays(2);
        List<CarBooking> carBookings = expected.stream().map(car -> buildCarBookingWithUserCarAndDates(user, car, startDate, endDate)).toList();
        given(carBookingDao.getCarBookings()).willReturn(carBookings);
        // when
        List<Car> actual = underTest.getCarsBookedByUser(userId);
        // then
        assertThat(actual).isNotNull().isNotEmpty().isEqualTo(expected);
        then(userService).should().findUserById(userId);
        then(carBookingDao).should().getCarBookings();
    }

    @Test
    @DisplayName("should throw exception while retrieving booked cars when user not found")
    void shouldThrowWhileRetrievingBookedCars_whenUserNotFound() {
        // given
        UUID userId = UUID.randomUUID();
        given(userService.findUserById(userId)).willReturn(Optional.empty());
        // when
        ThrowingCallable result = () -> underTest.getCarsBookedByUser(userId);
        // then
        assertThatThrownBy(result)
                .isInstanceOf(CarBookingException.class)
                .hasMessageContaining("No User found with ID:");
        then(userService).should().findUserById(userId);
        then(carBookingDao).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("should return all cars when no bookings exist")
    void shouldReturnAllCars_whenNoBookingsExist() {
        // given
        given(carBookingDao.getCarBookings()).willReturn(Collections.emptyList());
        List<Car> expected = Stream.generate(TestDataFactory::buildCar).limit(5).toList();
        given(carService.getCars()).willReturn(expected);
        // when
        List<Car> actual = underTest.getAvailableCars();
        // then
        assertThat(actual).isNotNull().isNotEmpty().isEqualTo(expected);
        then(carBookingDao).should().getCarBookings();
        then(carService).should().getCars();
    }

    @Test
    @DisplayName("should return only available cars when bookings exist")
    void shouldReturnOnlyAvailableCars_whenBookingsExist() {
        // given
        List<Car> bookedCars = Stream.generate(TestDataFactory::buildCar).limit(3).toList();
        LocalDate startDate = LocalDate.now().plusDays(1);
        LocalDate endDate = startDate.plusDays(2);
        List<CarBooking> carBookings = bookedCars.stream().map(car -> buildCarBookingWithUserCarAndDates(buildUser(), car, startDate, endDate)).toList();
        given(carBookingDao.getCarBookings()).willReturn(carBookings);
        List<Car> expected = Stream.generate(TestDataFactory::buildCar).limit(5).toList();
        given(carService.getCars()).willReturn(Stream.concat(bookedCars.stream(), expected.stream()).toList());
        // when
        List<Car> actual = underTest.getAvailableCars();
        // then
        assertThat(actual).isNotNull().isNotEmpty().isEqualTo(expected);
        then(carBookingDao).should().getCarBookings();
        then(carService).should().getCars();
    }

    @Test
    @DisplayName("should return only available electric cars when bookings exist")
    void shouldReturnOnlyAvailableElectricCars_whenBookingsExist() {
        // given
        List<Car> bookedCars = Stream.generate(TestDataFactory::buildCar).limit(3).toList();
        LocalDate startDate = LocalDate.now().plusDays(1);
        LocalDate endDate = startDate.plusDays(2);
        List<CarBooking> carBookings = bookedCars.stream().map(car -> buildCarBookingWithUserCarAndDates(buildUser(), car, startDate, endDate)).toList();
        given(carBookingDao.getCarBookings()).willReturn(carBookings);
        List<Car> expected = Stream.generate(() -> buildCarWithIdAndIsElectric(UUID.randomUUID(), true)).limit(2).toList();
        given(carService.getCars()).willReturn(Stream.concat(bookedCars.stream(), expected.stream()).toList());
        // when
        List<Car> actual = underTest.getAvailableElectricCars();
        // then
        assertThat(actual).isNotNull().isNotEmpty().isEqualTo(expected);
        then(carBookingDao).should().getCarBookings();
        then(carService).should().getCars();
    }

    @Test
    @DisplayName("should return true when no active car bookings exist")
    void shouldReturnTrue_whenNoActiveCarBookingsExist() {
        // given
        given(carBookingDao.getCarBookings()).willReturn(Collections.emptyList());
        // when
        boolean result = underTest.noActiveCarBookingsExist();
        // then
        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("should return false when active car bookings exist")
    void shouldReturnFalse_whenActiveCarBookingsExist() {
        // given
        List<CarBooking> carBookings = Stream.generate(TestDataFactory::buildCarBooking).limit(4).toList();
        given(carBookingDao.getCarBookings()).willReturn(carBookings);
        // when
        boolean result = underTest.noActiveCarBookingsExist();
        // then
        assertThat(result).isFalse();
    }
}