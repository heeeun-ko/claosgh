package com.claosgh.income;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

interface IncomeRepository extends Repository<Income, Long> {

	Income save(Income income);

	@EntityGraph(attributePaths = {"category", "paymentMethod"})
	Optional<Income> findByIdAndUser_Id(long id, long userId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<Income> findForUpdateByIdAndUser_Id(long id, long userId);

	@Query("""
			select i from Income i join fetch i.category left join fetch i.paymentMethod
			where i.user.id = :userId and i.receivedDate between :fromDate and :toDate
			and (:categoryId is null or i.category.id = :categoryId)
			and (:paymentMethodId is null or i.paymentMethod.id = :paymentMethodId)
			order by i.receivedDate desc, i.id desc
			""")
	List<Income> findInPeriod(long userId, LocalDate fromDate, LocalDate toDate, Long categoryId, Long paymentMethodId);

	void delete(Income income);
}
