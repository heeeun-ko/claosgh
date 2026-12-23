package com.claosgh.expense;

import java.util.Optional;

import org.springframework.data.repository.Repository;

public interface ExpenseRepository extends Repository<Expense, Long> {

	Expense save(Expense expense);

	Optional<Expense> findByIdAndUser_Id(Long id, Long userId);
}
