package com.claosgh.category;

import java.util.List;
import java.util.Optional;
import com.claosgh.user.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface CategoryRepository extends Repository<Category, Long> {

	Category save(Category category);

	Optional<Category> findByIdAndUser_Id(Long id, Long userId);

	@Lock(LockModeType.PESSIMISTIC_READ)
	Optional<Category> findForEntryByIdAndUser_Id(long id, long userId);

	@Query("""
			select u from User u where not exists (
				select c.id from Category c where c.user = u and c.type = :type
			)
			""")
	List<User> findUsersWithoutCategories(CategoryType type);

	@Query("""
			select c from Category c
			where c.user.id = :userId and c.type = :type and (:includeInactive = true or c.active = true)
			order by c.sortOrder, c.id
			""")
	List<Category> findSettings(long userId, CategoryType type, boolean includeInactive);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	List<Category> findAllByUser_IdAndTypeOrderById(long userId, CategoryType type);

	@Query("select coalesce(max(c.sortOrder), 0) from Category c where c.user.id = :userId and c.type = :type")
	int maxSortOrder(long userId, CategoryType type);

	boolean existsByUser_IdAndTypeAndName(long userId, CategoryType type, String name);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<Category> findForUpdateByIdAndUser_IdAndType(long id, long userId, CategoryType type);

	@Query("""
			select count(c) > 0 from Category c where c.id = :id and (
				exists (select e.id from Expense e where e.category = c)
				or exists (select i.id from Income i where i.category = c)
			)
			""")
	boolean isUsed(long id);

	void delete(Category category);
}
