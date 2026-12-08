package com.mohi.user;

import com.mohi.exception.CarBookingException;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class UserFileDataAccessService implements UserDao {
    private final String filePath;

    public UserFileDataAccessService(String filePath) {
        this.filePath = filePath;
    }

    @Override
    public List<User> getUsers(){
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(filePath)) {
            if (in == null) {
                throw new CarBookingException("Resource not found on classpath: " + filePath);
            }

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(in, StandardCharsets.UTF_8))) {
                return reader.lines()
                        .filter(line -> !line.isBlank())
                        .map(this::parseUser)
                        .toList();
            }
        } catch (IOException | UncheckedIOException e) {
            throw new CarBookingException("Error while reading " + filePath + ", " + e.getMessage());
        }
    }

    @Override
    public Optional<User> findUserById(UUID userId) {
        return getUsers().stream().filter(user -> userId.equals(user.getId())).findFirst();
    }

    private User parseUser(String line) {
        String[] values = line.split(",", 2);
        if (values.length < 2) {
            throw new CarBookingException("Invalid user line (expected 'id,name'): " + line);
        }

        try {
            UUID userId = UUID.fromString(values[0].trim());
            String name = values[1].trim();
            return new User(userId, name);
        } catch (IllegalArgumentException e) {
            throw new CarBookingException("Invalid user id in line: " + line + e.getMessage());
        }
    }
}