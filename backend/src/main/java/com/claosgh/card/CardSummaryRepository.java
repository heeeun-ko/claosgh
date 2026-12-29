package com.claosgh.card;

import java.time.LocalDate;
import java.util.List;

import com.claosgh.paymentmethod.PaymentMethod;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

interface CardSummaryRepository extends Repository<PaymentMethod, Long> {

	// 지출과 회차를 카드별로 먼저 집계해 할부 회차 수만큼 사용액이 중복되는 것을 막는다.
	@Query("""
			select m as card, coalesce(s.usedAmount, 0L) as usedAmount,
			       d.thisAmount as thisAmount, d.thisDate as thisDate,
			       d.nextAmount as nextAmount, d.nextDate as nextDate,
			       coalesce(sum(d.thisAmount) over (), 0L) as totalThisMonth,
			       coalesce(sum(d.nextAmount) over (), 0L) as totalNextMonth
			from PaymentMethod m
			left join (
				select e.paymentMethod.id as methodId, sum(e.amount) as usedAmount
				from Expense e
				where e.user.id = :userId and e.usedDate >= :startDate and e.usedDate < :nextStart
				  and e.performanceExcluded = false
				group by e.paymentMethod.id
			) s on s.methodId = m.id
			left join (
				select e.paymentMethod.id as methodId,
				       sum(p.amount) filter (where p.dueDate < :nextStart) as thisAmount,
				       min(p.dueDate) filter (where p.dueDate < :nextStart) as thisDate,
				       sum(p.amount) filter (where p.dueDate >= :nextStart) as nextAmount,
				       min(p.dueDate) filter (where p.dueDate >= :nextStart) as nextDate
				from CardPayment p join p.expense e
				where e.user.id = :userId and p.dueDate between :startDate and :nextEnd
				group by e.paymentMethod.id
			) d on d.methodId = m.id
			where m.user.id = :userId and m.type in (CREDIT, DEBIT)
			  and (m.active = true or d.methodId is not null)
			order by m.sortOrder, m.id
			""")
	List<CardRow> summarize(long userId, LocalDate startDate, LocalDate nextStart, LocalDate nextEnd);

	interface CardRow {
		PaymentMethod getCard();
		long getUsedAmount();
		Long getThisAmount();
		LocalDate getThisDate();
		Long getNextAmount();
		LocalDate getNextDate();
		long getTotalThisMonth();
		long getTotalNextMonth();
	}
}
