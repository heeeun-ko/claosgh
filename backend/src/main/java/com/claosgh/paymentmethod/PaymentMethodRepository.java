package com.claosgh.paymentmethod;

import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface PaymentMethodRepository extends Repository<PaymentMethod, Long> {

	PaymentMethod save(PaymentMethod paymentMethod);

	Optional<PaymentMethod> findByIdAndUser_Id(Long id, Long userId);

	@Lock(LockModeType.PESSIMISTIC_READ)
	Optional<PaymentMethod> findForEntryByIdAndUser_Id(long id, long userId);

	@Query("""
			select m from PaymentMethod m
			where m.user.id = :userId and (:includeInactive = true or m.active = true)
			order by m.sortOrder, m.id
			""")
	List<PaymentMethod> findSettings(long userId, boolean includeInactive);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	List<PaymentMethod> findAllByUser_IdOrderById(long userId);

	@Query("select coalesce(max(m.sortOrder), 0) from PaymentMethod m where m.user.id = :userId")
	int maxSortOrder(long userId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<PaymentMethod> findForUpdateByIdAndUser_Id(long id, long userId);

	@Query("""
			select count(m) > 0 from PaymentMethod m where m.id = :id and (
				exists (select e.id from Expense e where e.paymentMethod = m)
				or exists (select i.id from Income i where i.paymentMethod = m)
			)
			""")
	boolean isUsed(long id);

	void delete(PaymentMethod paymentMethod);
}
