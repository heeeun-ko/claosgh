package com.claosgh.person;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface PersonRepository extends Repository<Person, Long> {

	Person save(Person person);

	Optional<Person> findByIdAndUser_Id(Long id, Long userId);

	@Lock(LockModeType.PESSIMISTIC_READ)
	List<Person> findByUser_IdAndIdInOrderById(long userId, List<Long> ids);

	@Query("""
			select p from Person p
			where p.user.id = :userId and (:includeInactive = true or p.active = true)
			order by p.id
			""")
	List<Person> findSettings(long userId, boolean includeInactive);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<Person> findForUpdateByIdAndUser_Id(long id, long userId);
}
