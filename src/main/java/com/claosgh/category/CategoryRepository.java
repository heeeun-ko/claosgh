package com.claosgh.category;

import java.util.Optional;

import org.springframework.data.repository.Repository;

public interface CategoryRepository extends Repository<Category, Long> {

	Category save(Category category);

	Optional<Category> findByIdAndUser_Id(Long id, Long userId);
}
