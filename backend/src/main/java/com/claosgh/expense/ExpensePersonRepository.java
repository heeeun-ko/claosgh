package com.claosgh.expense;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface ExpensePersonRepository extends Repository<ExpensePerson, Long> {

	ExpensePerson save(ExpensePerson expensePerson);

	Optional<ExpensePerson> findByIdAndExpense_User_Id(Long id, Long userId);

	@Query("""
			select ep from ExpensePerson ep join fetch ep.person
			where ep.expense.user.id = :userId and ep.expense.id in :expenseIds and ep.person.user.id = :userId
			order by ep.person.id
			""")
	List<ExpensePerson> findForExpenses(long userId, List<Long> expenseIds);

	void delete(ExpensePerson link);
}
