package com.claosgh.expense;

import java.util.Optional;

import org.springframework.data.repository.Repository;

public interface ExpensePersonRepository extends Repository<ExpensePerson, Long> {

	ExpensePerson save(ExpensePerson expensePerson);

	Optional<ExpensePerson> findByIdAndExpense_User_Id(Long id, Long userId);
}
