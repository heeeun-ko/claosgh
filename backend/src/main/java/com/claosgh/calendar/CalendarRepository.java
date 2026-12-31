package com.claosgh.calendar;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import com.claosgh.expense.Expense;
import com.claosgh.paymentmethod.PaymentMethod;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

interface CalendarRepository extends Repository<Expense, Long> {

	@Query("""
			select e.usedDate as spentOn, sum(e.myAmount) as spent, count(e) as expenseCount,
			       sum(sum(e.myAmount)) over () as totalSpent
			from Expense e
			where e.user.id = :userId and e.usedDate between :startDate and :endDate
			group by e.usedDate order by e.usedDate
			""")
	List<DayRow> spending(long userId, LocalDate startDate, LocalDate endDate);

	@Query("""
			select i.receivedDate as receivedOn, sum(i.amount) as amount, count(i) as incomeCount,
			       sum(sum(i.amount)) over () as totalIncome
			from Income i
			where i.user.id = :userId and i.receivedDate between :startDate and :endDate
			group by i.receivedDate order by i.receivedDate
			""")
	List<IncomeRow> income(long userId, LocalDate startDate, LocalDate endDate);

	@Query("""
			select m.id as paymentMethodId, m.name as name, p.dueDate as dueDate, sum(p.amount) as amount
			from CardPayment p join p.expense e join e.paymentMethod m
			where e.user.id = :userId and m.user.id = :userId and p.dueDate between :startDate and :endDate
			group by m.id, m.name, p.dueDate order by p.dueDate, m.id
			""")
	List<PaymentRow> payments(long userId, LocalDate startDate, LocalDate endDate);

	@Query("""
			select m from PaymentMethod m
			where m.user.id = :userId and m.active = true and m.annualFee.month = :feeMonth
			order by m.annualFee.day, m.id
			""")
	List<PaymentMethod> annualFees(long userId, int feeMonth);

	@Query("select u.birthday from User u where u.id = :userId")
	Optional<LocalDate> birthday(long userId);

	interface DayRow {
		LocalDate getSpentOn();
		long getSpent();
		long getExpenseCount();
		long getTotalSpent();
	}

	interface IncomeRow {
		LocalDate getReceivedOn();
		long getAmount();
		long getIncomeCount();
		long getTotalIncome();
	}

	interface PaymentRow {
		long getPaymentMethodId();
		String getName();
		LocalDate getDueDate();
		long getAmount();
	}
}
