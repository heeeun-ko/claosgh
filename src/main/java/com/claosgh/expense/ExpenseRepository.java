package com.claosgh.expense;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface ExpenseRepository extends Repository<Expense, Long> {

	Expense save(Expense expense);

	Optional<Expense> findByIdAndUser_Id(Long id, Long userId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<Expense> findForUpdateByIdAndUser_Id(long id, long userId);

	@Query("""
			select e from Expense e join fetch e.category left join fetch e.paymentMethod
			where e.user.id = :userId and e.usedDate between :fromDate and :toDate
			and (:categoryId is null or e.category.id = :categoryId)
			and (:paymentMethodId is null or e.paymentMethod.id = :paymentMethodId)
			order by e.usedDate desc, e.id desc
			""")
	List<Expense> findInPeriod(long userId, LocalDate fromDate, LocalDate toDate, Long categoryId, Long paymentMethodId);

	void delete(Expense expense);
}
