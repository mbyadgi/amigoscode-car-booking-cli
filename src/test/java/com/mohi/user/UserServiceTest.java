package com.mohi.user;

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

import static com.mohi.util.TestDataFactory.buildUserWithId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

@DisplayName("User Service Tests")
@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock
    private UserDao userDao;

    @InjectMocks
    private UserService underTest;

    @Test
    @DisplayName("Should return list of users when records exist")
    void shouldReturnUsers_whenUsersExist() {
        // given
        List<User> expected = Stream.generate(TestDataFactory::buildUser).limit(5).toList();
        given(userDao.getUsers()).willReturn(expected);
        // when
        List<User> actual = underTest.getUsers();
        // then
        assertThat(actual).isNotNull().isNotEmpty().isEqualTo(expected);
        then(userDao).should().getUsers();
    }

    @Test
    @DisplayName("should return user when a matching ID exists")
    void shouldReturnUser_whenUserExists() {
        // given
        UUID userId = UUID.randomUUID();
        User expected = buildUserWithId(userId);
        given(userDao.findUserById(userId)).willReturn(Optional.of(expected));
        // when
        Optional<User> actual = underTest.findUserById(userId);
        // then
        assertThat(actual).isNotEmpty();
        assertThat(actual.get()).isEqualTo(expected);
        then(userDao).should().findUserById(userId);
    }

    @Test
    @DisplayName("should return empty Optional when no user matches the ID")
    void shouldReturnEmpty_whenUserDoesNotExist() {
        // given
        UUID invalidUserId = UUID.randomUUID();
        given(userDao.findUserById(invalidUserId)).willReturn(Optional.empty());
        // when
        Optional<User> result = underTest.findUserById(invalidUserId);
        // then
        assertThat(result).isEmpty();
        then(userDao).should().findUserById(invalidUserId);
    }
}