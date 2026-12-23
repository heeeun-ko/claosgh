package com.claosgh.cardpayment;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface CardPaymentRepository extends Repository<CardPayment, Long> {

	CardPayment save(CardPayment cardPayment);

	Optional<CardPayment> findByIdAndExpense_User_Id(Long id, Long userId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<CardPayment> findForUpdateByIdAndExpense_User_Id(long id, long userId);

	@Modifying
	@Query("""
			delete from CardPayment p where p.expense.id = :expenseId
			and p.expense.id in (select e.id from Expense e where e.user.id = :userId)
			""")
	void deleteForExpense(long userId, long expenseId);

	@Query("""
			select p from CardPayment p where p.expense.user.id = :userId and p.expense.id in :expenseIds
			order by p.expense.id, p.installmentNo
			""")
	List<CardPayment> findForExpenses(long userId, List<Long> expenseIds);

	@Query("""
			select p as payment, sum(p.amount) over () as totalAmount
			from CardPayment p join fetch p.expense e join fetch e.paymentMethod m
			where e.user.id = :userId and m.user.id = :userId and p.dueDate between :startDate and :endDate
			and (:paymentMethodId is null or m.id = :paymentMethodId)
			order by p.dueDate, p.id
			""")
	List<MonthlyRow> findMonthly(long userId, LocalDate startDate, LocalDate endDate, Long paymentMethodId);

	interface MonthlyRow {
		CardPayment getPayment();
		long getTotalAmount();
	}
}
