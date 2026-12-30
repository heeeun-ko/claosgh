package com.claosgh.user;

import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface UserRepository extends Repository<User, Long> {

	User save(User user);

	Optional<User> findById(Long id);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<User> findForUpdateById(Long id);

	Optional<User> findByEmail(String email);

	boolean existsByEmailIgnoreCase(String email);

	long count();

	@Modifying
	@Query(value = "lock table users in share row exclusive mode", nativeQuery = true)
	void lockForAccountCreation();
}
