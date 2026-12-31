package com.school.management.repository;

import com.school.management.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * @Repository marks a data-access bean. By extending JpaRepository we get
 * save(), findById(), findAll(Pageable), deleteById() ... for free.
 * Spring Data also builds queries from method NAMES: findByUsername
 * becomes "SELECT u FROM User u WHERE u.username = ?".
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);
}
