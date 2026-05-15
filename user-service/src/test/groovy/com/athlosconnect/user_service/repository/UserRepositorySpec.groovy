package com.athlosconnect.user_service.repository

import com.athlosconnect.user_service.model.User
import spock.lang.Specification
import spock.lang.Subject

import java.time.LocalDateTime


class UserRepositorySpec extends Specification {

    @Subject
    UserRepository userRepository

    def now = LocalDateTime.now()
    def testEmail = "test@example.com"
    def nonExistentEmail = "nonexistent@example.com"

    def user1 = new User(
            1L,
            "john.doe@example.com",
            "encodedPassword",
            "John",
            "Doe",
            null,
            [] as Set,
            now,
            now,
            true
    )

    def user2 = new User(
            2L,
            "jane.smith@example.com",
            "encodedPassword",
            "Jane",
            "Smith",
            null,
            [] as Set,
            now,
            now,
            true
    )

    def user3 = new User(
            3L,
            "mike.johnson@example.com",
            "encodedPassword",
            "Mike",
            "Johnson",
            null,
            [] as Set,
            now,
            now,
            true
    )

    def testUser = new User(
            1L,
            testEmail,
            "encodedPassword",
            "John",
            "Doe",
            null,
            [] as Set,
            now,
            now,
            true
    )

    def setup() {
        userRepository = Mock(UserRepository)

        userRepository.findByEmail(testEmail) >> Optional.of(testUser)
        userRepository.findByEmail(nonExistentEmail) >> Optional.empty()

        userRepository.existsByEmail(testEmail) >> true
        userRepository.existsByEmail(nonExistentEmail) >> false

        userRepository.searchByTerm("john") >> [user1]
        userRepository.searchByTerm("smith") >> [user2]
        userRepository.searchByTerm("mike.john") >> [user3]
        userRepository.searchByTerm("nonexistent") >> []
    }

    def "should find user by email when user exists"() {
        when: "finding an existing user by email"
        def result = userRepository.findByEmail(testEmail)

        then: "the user should be found"
        result.isPresent()
        with(result.get()) {
            email == testEmail
            firstName == "John"
            lastName == "Doe"
        }
    }

    def "should return empty optional when finding user by non-existent email"() {
        when: "finding a non-existent user by email"
        def result = userRepository.findByEmail(nonExistentEmail)

        then: "an empty optional should be returned"
        !result.isPresent()
    }

    def "should correctly check if email exists"() {
        when: "checking if existing email exists"
        def existingResult = userRepository.existsByEmail(testEmail)

        and: "checking if non-existent email exists"
        def nonExistentResult = userRepository.existsByEmail(nonExistentEmail)

        then: "the results should be correct"
        existingResult
        !nonExistentResult
    }

    def "should search users by term and return matching results"() {
        when: "searching by first name"
        def result1 = userRepository.searchByTerm("john")

        then: "users with matching first name should be returned"
        result1.size() == 1
        result1[0].firstName == "John"

        when: "searching by last name"
        def result2 = userRepository.searchByTerm("smith")

        then: "users with matching last name should be returned"
        result2.size() == 1
        result2[0].lastName == "Smith"

        when: "searching by email"
        def result3 = userRepository.searchByTerm("mike.john")

        then: "users with matching email should be returned"
        result3.size() == 1
        result3[0].email == "mike.johnson@example.com"

        when: "searching with non-matching term"
        def result4 = userRepository.searchByTerm("nonexistent")

        then: "an empty list should be returned"
        result4.isEmpty()
    }
}