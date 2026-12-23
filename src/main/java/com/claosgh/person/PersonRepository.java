package com.claosgh.person;

import java.util.Optional;

import org.springframework.data.repository.Repository;

public interface PersonRepository extends Repository<Person, Long> {

	Person save(Person person);

	Optional<Person> findByIdAndUser_Id(Long id, Long userId);
}
