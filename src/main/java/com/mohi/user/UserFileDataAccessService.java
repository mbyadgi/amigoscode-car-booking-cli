package com.mohi.user;

import com.mohi.exception.CarBookingException;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class UserFileDataAccessService implements UserDao {
    private final String filePath;

    public UserFileDataAccessService(String filePath) {
        this.filePath = filePath;
    }

    @Override
    public List<User> getUsers() {
        try (
                InputStream in = openStream();
                BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))
        ) {
            return reader.lines()
                    .filter(line -> !line.isBlank())
                    .map(this::parseUser)
                    .toList();
        } catch (IOException | UncheckedIOException e) {
            throw new CarBookingException("Error while reading " + filePath + ", " + e.getMessage());
        }
    }

    @Override
    public Optional<User> findUserById(UUID userId) {
        return getUsers().stream().filter(user -> userId.equals(user.getId())).findFirst();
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
            throw new CarBookingException("Invalid user record: " + line + ", reason: " + e.getMessage());
        }
    }
}