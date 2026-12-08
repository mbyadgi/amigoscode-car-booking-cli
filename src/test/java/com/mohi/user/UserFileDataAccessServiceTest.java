package com.mohi.user;

import com.mohi.exception.CarBookingException;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("User File Data Access Service Tests")
class UserFileDataAccessServiceTest {
    private UserFileDataAccessService underTest;

    @BeforeEach
    void setUp() {
        underTest = new UserFileDataAccessService("users.csv");
    }

    @Test
    @DisplayName("Should return list of users when records exist in file")
    void shouldReturnUsers_whenUsersExist() {
        // when
        List<User> result = underTest.getUsers();
        // then
        assertThat(result).isNotNull().isNotEmpty().hasSize(4);
        assertThat(result).extracting(User::getName).contains("Tony Stark", "Peter Parker", "Steve Rogers", "Natasha Romanoff");
    }

    @Test
    @DisplayName("should return user when a matching ID exists")
    void shouldReturnUser_whenUserExists() {
        // given
        UUID userId = UUID.fromString("a1804d5e-0d36-4a5c-8f7d-9ea101bdd6ce");
        User expected = new User(userId, "Peter Parker");
        // when
        Optional<User> actual = underTest.findUserById(userId);
        // then
        assertThat(actual).isNotEmpty();
        assertThat(actual.get()).isEqualTo(expected);
    }

    @Test
    @DisplayName("should return empty Optional when no user matches the ID")
    void shouldReturnEmpty_whenUserDoesNotExist() {
        // given
        UUID invalidId = UUID.fromString("b120a6bb-f367-4be8-acf2-d3ae65bdd4a5");
        // when
        Optional<User> result = underTest.findUserById(invalidId);
        // then
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("should throw exception when file not found")
    void shouldThrowException_whenFileDoesNotExist() {
        // given
        underTest = new UserFileDataAccessService("noFile.csv");
        // when
        ThrowingCallable result = () -> underTest.getUsers();
        // then
        assertThatThrownBy(result)
                .isInstanceOf(CarBookingException.class)
                .hasMessageContaining("Resource not found on classpath: noFile.csv");
    }
}