package com.mohi.booking;

import com.mohi.exception.CarBookingException;
import com.mohi.util.TestDataFactory;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.*;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static com.mohi.util.TestDataFactory.buildCarBooking;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Car Booking Array Data Access Service Tests")
class CarBookingArrayDataAccessServiceTest {
    private CarBookingArrayDataAccessService underTest;

    @BeforeEach
    void setUp() {
        CarBookingArrayDataAccessService.clearBookings();
        underTest = new CarBookingArrayDataAccessService();
    }

    @Test
    @DisplayName("should return empty list when no car bookings have been done")
    void shouldReturnEmptyList_whenCarBookingsDoesNotExist() {
        // when
        List<CarBooking> result = underTest.getCarBookings();
        // then
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("should return empty Optional when no car booking matches the ID")
    void shouldReturnEmptyOptional_whenCarBookingDoesNotExist() {
        // given
        UUID invalidBookingId = UUID.randomUUID();
        // when
        Optional<CarBooking> result = underTest.findCarBookingById(invalidBookingId);
        // then
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("should save car booking when valid booking is done")
    void shouldSaveCarBooking_whenValidBookingIsDone() {
        // given
        CarBooking expected = buildCarBooking();
        // when
        CarBooking actual = underTest.saveCarBooking(expected);
        // then
        assertThat(actual).isNotNull().isEqualTo(expected);
    }

    @Test
    @DisplayName("should save and retrieve car booking when valid booking is done")
    void shouldSaveAndRetrieveCarBooking_whenValidBookingIsDone() {
        // given
        CarBooking expected = buildCarBooking();
        underTest.saveCarBooking(expected);
        // when
        Optional<CarBooking> actual = underTest.findCarBookingById(expected.getId());
        // then
        assertThat(actual).isNotEmpty();
        assertThat(actual.get()).isEqualTo(expected);
    }

    @Test
    @DisplayName("should save and retrieve all car bookings when valid bookings are done")
    void shouldSaveAndRetrieveAllCarBookings_whenValidBookingsAreDone() {
        // given
        int expectedNumberOfBookings = 3;
        List<CarBooking> expected = Stream.generate(TestDataFactory::buildCarBooking).limit(expectedNumberOfBookings).toList();
        expected.forEach(underTest::saveCarBooking);
        // when
        List<CarBooking> actual = underTest.getCarBookings();
        // then
        assertThat(actual)
                .isNotNull()
                .isNotEmpty()
                .hasSize(expectedNumberOfBookings)
                .isEqualTo(expected);
    }

    @Test
    @DisplayName("should cancel car booking when booking is cancelled")
    void shouldCancelCarBooking_whenBookingIsCancelled() {
        // given
        CarBooking carBooking = buildCarBooking();
        underTest.saveCarBooking(carBooking);
        // when
        CarBooking result = underTest.cancelCarBooking(carBooking.getId());
        // then
        assertThat(result).isNotNull();
        assertThat(result.getBookingStatus()).isEqualTo(BookingStatus.CANCELLED);
    }

    @Test
    @DisplayName("should throw exception while canceling booking when no car booking matches the ID")
    void shouldThrowExceptionWhileCanceling_whenBookingNotFound() {
        // given
        UUID invalidBookingId = UUID.randomUUID();
        // when
        ThrowingCallable result = () -> underTest.cancelCarBooking(invalidBookingId);
        // then
        assertThatThrownBy(result)
                .isInstanceOf(CarBookingException.class)
                .hasMessageContaining("No booking found for ID:");
    }
}