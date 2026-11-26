package org.datavoice.recordingmanager.repository;

import org.datavoice.recordingmanager.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Provides database access and username lookup for application users.
 *
 * @author Brandon N
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Finds a user by their unique username.
     *
     * @param username username to look up
     * @return the matching user, or an empty optional when none exists
     */
    Optional<User> findByUsername(String username);

    /**
     * Checks whether a user with the supplied username exists.
     *
     * @param username username to check
     * @return {@code true} when a matching user exists
     */
    boolean existsByUsername(String username);
}
