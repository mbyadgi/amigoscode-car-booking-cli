package com.mohi.car;

import com.mohi.exception.CarBookingException;
import com.mohi.user.User;
import com.mohi.user.UserFileDataAccessService;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@DisplayName("Car File Data Access Service Tests")
class CarFileDataAccessServiceTest {
    @TempDir
    Path tempDir;

    @Test
    @DisplayName("Should return list of cars when records exist in file")
    void shouldReturnCars_whenCarsExist() throws IOException {
        // given
        Path tempFile = tempDir.resolve("cars.csv");
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        UUID id3 = UUID.randomUUID();
        UUID id4 = UUID.randomUUID();
        List<String> testData = List.of(
                id1 + ", MCL1012, 65.90, BMW, false",
                id2 + ", SCD9876, 111.58, AUDI, false",
                id3 + ", KZ4321, 179.61, MERCEDES, true",
                id4 + ", DNU246, 84.66, TESLA, true"
        );
        Files.write(tempFile, testData);
        CarFileDataAccessService underTest = new CarFileDataAccessService(tempFile.toString());
        // when
        List<Car> result = underTest.getCars();
        // then
        assertThat(result)
                .isNotNull()
                .isNotEmpty()
                .hasSize(4)
                .extracting(Car::getId, Car::getRegNumber, Car::getRentalPricePerDay, Car::getBrand, Car::isElectric)
                .containsExactly(
                        tuple(id1, "MCL1012", new BigDecimal("65.90"), Brand.BMW, false),
                        tuple(id2, "SCD9876", new BigDecimal("111.58"), Brand.AUDI, false),
                        tuple(id3, "KZ4321", new BigDecimal("179.61"), Brand.MERCEDES, true),
                        tuple(id4, "DNU246", new BigDecimal("84.66"), Brand.TESLA, true)
                        );
    }

    @Test
    @DisplayName("should ignore blank lines and trim  whitespace")
    void shouldIgnoreBlankLinesAndTrimWhitespace() throws IOException {
        // given
        Path tempFile = tempDir.resolve("cars-with-blanks.csv");
        UUID id = UUID.randomUUID();
        String csvContent = "\n   \n  " + id + " ,   NRE808  , 115.55  , TOYOTA  , false\n\n";
        Files.writeString(tempFile, csvContent);
        CarFileDataAccessService underTest = new CarFileDataAccessService(tempFile.toString());
        // when
        List<Car> result = underTest.getCars();
        // then
        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getId()).isEqualTo(id);
        assertThat(result.getFirst().getRegNumber()).isEqualTo("NRE808");
        assertThat(result.getFirst().getRentalPricePerDay()).isEqualTo(new BigDecimal("115.55"));
        assertThat(result.getFirst().getBrand()).isEqualTo(Brand.TOYOTA);
        assertThat(result.getFirst().isElectric()).isFalse();
    }

    @Test
    @DisplayName("should return empty list when file is empty")
    void shouldReturnEmptyList_whenFileIsEmpty() throws IOException {
        // given
        Path tempFile = tempDir.resolve("empty.csv");
        Files.writeString(tempFile, "");
        CarFileDataAccessService underTest = new CarFileDataAccessService(tempFile.toString());
        // when
        List<Car> result = underTest.getCars();
        // then
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("should throw exception when file does not exist")
    void shouldThrowException_whenFileDoesNotExist() {
        // given
        Path nonExistentFile = tempDir.resolve("does-not-exist.csv");
        CarFileDataAccessService underTest = new CarFileDataAccessService(nonExistentFile.toString());
        // when
        ThrowingCallable result = underTest::getCars;
        // then
        assertThatThrownBy(result)
                .isInstanceOf(CarBookingException.class)
                .hasMessageContaining("File not found on filesystem or classpath:");
    }

    @ParameterizedTest(name = "Invalid CSV content: \"{0}\"")
    @ValueSource(strings = {
            "550e8400-e29b-41d4-a716-446655440000 LAM77 85.06 BMW false", // Missing comma
            "not-a-valid-uuid, BXY789E, 172.13, AUDI, true",              // Malformed UUID
            ", MAB1234E, 108.47, MERCEDES, true",                         // Empty UUID
            "12345, HHGO42E, 174.56, TOYOTA, true"                        // Numeric ID instead of UUID
    })
    @DisplayName("should throw exception when line format is invalid")
    void shouldThrowException_whenLineFormatIsInvalid(String invalidLine) throws IOException {
        // given
        Path tempFile = tempDir.resolve("invalid-cars.csv");
        Files.writeString(tempFile, invalidLine);
        CarFileDataAccessService underTest = new CarFileDataAccessService(tempFile.toString());
        // when
        ThrowingCallable result = underTest::getCars;
        // then
        assertThatThrownBy(result)
                .isInstanceOf(CarBookingException.class)
                .hasMessageContaining("Invalid car");
    }

    @Test
    @DisplayName("should return car when a matching ID exists")
    void shouldReturnCar_whenCarExists() throws IOException {
        // given
        Path tempFile = tempDir.resolve("users.csv");
        UUID expectedCarId = UUID.randomUUID();
        String csvContent = String.join("\n",
                UUID.randomUUID() + ", KZ4321, 179.61, MERCEDES, false",
                expectedCarId + ", FEV555E, 135.45, TESLA, true"
        );
        Files.writeString(tempFile, csvContent);
        CarFileDataAccessService underTest = new CarFileDataAccessService(tempFile.toString());
        // when
        Optional<Car> result = underTest.findCarById(expectedCarId);
        // then
        assertThat(result)
                .isPresent()
                .get()
                .satisfies(car -> {
                    assertThat(car.getId()).isEqualTo(expectedCarId);
                    assertThat(car.getRegNumber()).isEqualTo("FEV555E");
                    assertThat(car.getRentalPricePerDay()).isEqualTo(new BigDecimal("135.45"));
                    assertThat(car.getBrand()).isEqualTo(Brand.TESLA);
                    assertThat(car.isElectric()).isTrue();
                });
    }

    @Test
    @DisplayName("should return empty Optional when no car matches the ID")
    void shouldReturnEmpty_whenCarDoesNotExist() throws IOException {
        // given
        Path tempFile = tempDir.resolve("cars.csv");
        Files.writeString(tempFile, UUID.randomUUID() + ", MAB1234E, 108.47, MERCEDES, true");
        CarFileDataAccessService underTest = new CarFileDataAccessService(tempFile.toString());
        // when
        Optional<Car> result = underTest.findCarById(UUID.randomUUID());
        // then
        assertThat(result).isEmpty();
    }
}