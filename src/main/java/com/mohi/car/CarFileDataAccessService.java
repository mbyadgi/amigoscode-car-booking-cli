package com.mohi.car;

import com.mohi.exception.CarBookingException;

import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class CarFileDataAccessService implements CarDao {
    private final String filePath;

    public CarFileDataAccessService(String filePath) {
        this.filePath = filePath;
    }

    @Override
    public List<Car> getCars() {
        try (
                InputStream in = openStream();
                BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))
        ) {
            return reader.lines()
                    .filter(line -> !line.isBlank())
                    .map(this::parseCar)
                    .toList();
        } catch (IOException | UncheckedIOException e) {
            throw new CarBookingException("Error while reading " + filePath + ", " + e.getMessage());
        }
    }

    @Override
    public Optional<Car> findCarById(UUID carId) {
        return getCars().stream().filter(car -> carId.equals(car.getId())).findFirst();
    }

    private InputStream openStream() throws IOException {
        Path path = Path.of(filePath);
        if (Files.exists(path)) {
            return Files.newInputStream(path);
        }

        InputStream classpathStream = getClass().getClassLoader().getResourceAsStream(filePath);
        if (classpathStream != null) {
            return classpathStream;
        }

        throw new CarBookingException("File not found on filesystem or classpath: " + filePath);
    }

    private Car parseCar(String line) {
        String[] values = line.split(",", 5);
        if (values.length < 5) {
            throw new CarBookingException("Invalid car line (expected 'id,regNumber,rentalPricePerDay,brand,isElectric'): " + line);
        }

        try {
            UUID carId = UUID.fromString(values[0].trim());
            String regNumber = values[1].trim();
            BigDecimal rentalPricePerDay = new BigDecimal(values[2].trim());
            Brand brand = Brand.valueOf(values[3].trim());
            boolean isElectric = Boolean.parseBoolean(values[4].trim());
            return new Car(carId, regNumber, rentalPricePerDay, brand, isElectric);
        } catch (IllegalArgumentException e) {
            throw new CarBookingException("Invalid car record: " + line + ", reason: " + e.getMessage());
        }
    }
}