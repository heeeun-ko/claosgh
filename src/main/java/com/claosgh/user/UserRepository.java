package com.claosgh.user;

import java.util.Optional;

import org.springframework.data.repository.Repository;

public interface UserRepository extends Repository<User, Long> {

	User save(User user);

	Optional<User> findById(Long id);
}
