package com.mohi.user;

import com.mohi.exception.CarBookingException;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@DisplayName("User File Data Access Service Tests")
class UserFileDataAccessServiceTest {
    @TempDir
    Path tempDir;

    @Test
    @DisplayName("Should return list of users when records exist in file")
    void shouldReturnUsers_whenUsersExist() throws IOException {
        // given
        Path tempFile = tempDir.resolve("users.csv");
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        List<String> testData = List.of(
                id1 + ", Tony Stark",
                id2 + ", Peter Parker"
        );
        Files.write(tempFile, testData);
        UserFileDataAccessService underTest = new UserFileDataAccessService(tempFile.toString());
        // when
        List<User> result = underTest.getUsers();
        // then
        assertThat(result)
                .isNotNull()
                .isNotEmpty()
                .hasSize(2)
                .extracting(User::getId, User::getName)
                .containsExactly(tuple(id1, "Tony Stark"),tuple(id2, "Peter Parker"));
    }

    @Test
    @DisplayName("should ignore blank lines and trim  whitespace")
    void shouldIgnoreBlankLinesAndTrimWhitespace() throws IOException {
        // given
        Path tempFile = tempDir.resolve("users-with-blanks.csv");
        UUID id = UUID.randomUUID();
        String csvContent = "\n   \n  " + id + " ,   Alice Smith  \n\n";
        Files.writeString(tempFile, csvContent);
        UserFileDataAccessService underTest = new UserFileDataAccessService(tempFile.toString());
        // when
        List<User> result = underTest.getUsers();
        // then
        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getId()).isEqualTo(id);
        assertThat(result.getFirst().getName()).isEqualTo("Alice Smith");
    }

    @Test
    @DisplayName("should return empty list when file is empty")
    void shouldReturnEmptyList_whenFileIsEmpty() throws IOException {
        // given
        Path tempFile = tempDir.resolve("empty.csv");
        Files.writeString(tempFile, "");
        UserFileDataAccessService underTest = new UserFileDataAccessService(tempFile.toString());
        // when
        List<User> result = underTest.getUsers();
        // then
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("should throw exception when file does not exist")
    void shouldThrowException_whenFileDoesNotExist() {
        // given
        Path nonExistentFile = tempDir.resolve("does-not-exist.csv");
        UserFileDataAccessService underTest = new UserFileDataAccessService(nonExistentFile.toString());
        // when
        ThrowingCallable result = underTest::getUsers;
        // then
        assertThatThrownBy(result)
                .isInstanceOf(CarBookingException.class)
                .hasMessageContaining("File not found on filesystem or classpath:");
    }

    @ParameterizedTest(name = "Invalid CSV content: \"{0}\"")
    @ValueSource(strings = {
            "550e8400-e29b-41d4-a716-446655440000 Alice", // Missing comma
            "not-a-valid-uuid, Alice",                    // Malformed UUID
            ", Alice",                                    // Empty UUID
            "12345, Bob"                                  // Numeric ID instead of UUID
    })
    @DisplayName("should throw exception when line format is invalid")
    void shouldThrowException_whenLineFormatIsInvalid(String invalidLine) throws IOException {
        // given
        Path tempFile = tempDir.resolve("invalid-users.csv");
        Files.writeString(tempFile, invalidLine);
        UserFileDataAccessService underTest = new UserFileDataAccessService(tempFile.toString());
        // when
        ThrowingCallable result = underTest::getUsers;
        // then
        assertThatThrownBy(result)
                .isInstanceOf(CarBookingException.class)
                .hasMessageContaining("Invalid user");
    }

    @Test
    @DisplayName("should return user when a matching ID exists")
    void shouldReturnUser_whenUserExists() throws IOException {
        // given
        Path tempFile = tempDir.resolve("users.csv");
        UUID expectedUserId = UUID.randomUUID();
        String csvContent = String.join("\n",
                UUID.randomUUID() + ", Alice",
                expectedUserId + ", Expected User"
        );
        Files.writeString(tempFile, csvContent);
        UserFileDataAccessService underTest = new UserFileDataAccessService(tempFile.toString());
        // when
        Optional<User> result = underTest.findUserById(expectedUserId);
        // then
        assertThat(result)
                .isPresent()
                .get()
                .satisfies(user -> {
                    assertThat(user.getId()).isEqualTo(expectedUserId);
                    assertThat(user.getName()).isEqualTo("Expected User");
                });
    }

    @Test
    @DisplayName("should return empty Optional when no user matches the ID")
    void shouldReturnEmpty_whenUserDoesNotExist() throws IOException {
        // given
        Path tempFile = tempDir.resolve("users.csv");
        Files.writeString(tempFile, UUID.randomUUID() + ", Alice");
        UserFileDataAccessService underTest = new UserFileDataAccessService(tempFile.toString());
        // when
        Optional<User> result = underTest.findUserById(UUID.randomUUID());
        // then
        assertThat(result).isEmpty();
    }
}