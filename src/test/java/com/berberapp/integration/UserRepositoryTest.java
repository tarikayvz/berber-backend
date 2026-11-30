
package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.entity.User;
import com.berberapp.repository.UserRepository;

@Transactional
class UserRepositoryTest extends BaseIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    // Yardimci metot
    private User createUser(String email) {

        User user = new User();

        user.setName("Test Kullanici");
        user.setEmail(email);
        user.setPassword("test-password");
        user.setPhone("05551234567");
        user.setRole("CUSTOMER");

        return userRepository.saveAndFlush(user);
    }

    // Test 1: Kullanici kaydetme

    @Test
    void shouldSaveUser() {

        User user = createUser("test@example.com");

        assertNotNull(user.getId());

        assertEquals(
            "test@example.com",
            user.getEmail());

        assertEquals(
            "CUSTOMER",
            user.getRole());
    }

    // Test 2: Email ile kullanici bulma

    @Test
    void shouldFindUserByEmail() {

        createUser("ahmet@example.com");

        Optional<User> result =
            userRepository.findByEmail(
                "ahmet@example.com");

        assertTrue(result.isPresent());

        assertEquals(
            "ahmet@example.com",
            result.get().getEmail());
    }

    // Test 3: Email mevcut mu?

    @Test
    void shouldCheckEmailExists() {

        createUser("mehmet@example.com");

        assertTrue(
            userRepository.existsByEmail(
                "mehmet@example.com"));

        assertFalse(
            userRepository.existsByEmail(
                "unknown@example.com"));
    }

    // Test 4: Ayni email tekrar kaydedilemez

    @Test
    void shouldRejectDuplicateEmail() {

        createUser("duplicate@example.com");

        assertThrows(
            DataIntegrityViolationException.class,
            () -> createUser("duplicate@example.com")
        );
    }

    // Test 5: Kullanici kilitleme sorgusu

    @Test
    void shouldFindUserForUpdate() {

        User user =
            createUser("locked@example.com");

        Optional<User> result =
            userRepository.findByEmailForUpdate(
                "locked@example.com");

        assertTrue(result.isPresent());

        assertEquals(
            user.getId(),
            result.get().getId());
    }
}
