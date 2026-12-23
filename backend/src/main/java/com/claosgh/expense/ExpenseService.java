package com.claosgh.expense;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;

import com.claosgh.cardpayment.CardPaymentService;
import com.claosgh.category.CategoryService;
import com.claosgh.expense.dto.ExpenseRequest;
import com.claosgh.expense.dto.ExpenseResponse;
import com.claosgh.global.error.BusinessException;
import com.claosgh.global.error.ErrorCode;
import com.claosgh.paymentmethod.PaymentMethod;
import com.claosgh.paymentmethod.PaymentMethodService;
import com.claosgh.person.PersonService;
import com.claosgh.user.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.claosgh.global.DomainChecks.requireField;

@Service
@RequiredArgsConstructor
@Transactional
public class ExpenseService {

	private final ExpenseRepository expenses;
	private final ExpensePersonRepository companions;
	private final CardPaymentService payments;
	private final UserService users;
	private final CategoryService categories;
	private final PaymentMethodService methods;
	private final PersonService persons;

	public ExpenseResponse create(long userId, ExpenseRequest request) {
		request.requireUniquePersons();
		var expense = new Expense(users.requireUser(userId), categories.requireForExpense(userId, request.categoryId()),
				paymentMethod(userId, request.paymentMethodId()), request.title().strip(), request.amount(),
				request.usedDate(), request.installmentMonths(), request.performanceExcluded(), request.memo());
		expenses.save(expense);
		savePersons(userId, expense, request.personIds(), List.of());
		payments.createFor(expense);
		return responses(userId, List.of(expense)).getFirst();
	}

	@Transactional(readOnly = true)
	public List<ExpenseResponse> list(long userId, LocalDate from, LocalDate to, Long categoryId, Long paymentMethodId) {
		requireField(!from.isAfter(to), "to", "종료일은 시작일과 같거나 이후여야 합니다.");
		requireField(to.isBefore(from.plusYears(1)), "to", "시작일의 1년 뒤 전날까지만 조회할 수 있습니다.");
		return responses(userId, expenses.findInPeriod(userId, from, to, categoryId, paymentMethodId));
	}

	@Transactional(readOnly = true)
	public ExpenseResponse detail(long userId, long id) {
		var expense = expenses.findByIdAndUser_Id(id, userId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
		return responses(userId, List.of(expense)).getFirst();
	}

	public ExpenseResponse update(long userId, long id, ExpenseRequest request) {
		var expense = forUpdate(userId, id);
		request.requireUniquePersons();
		boolean recalculate = expense.revise(categories.requireForExpense(userId, request.categoryId()),
				paymentMethod(userId, request.paymentMethodId()), request.title().strip(), request.amount(),
				request.usedDate(), request.installmentMonths(), request.performanceExcluded(), request.memo());
		savePersons(userId, expense, request.personIds(), companions.findForExpenses(userId, List.of(id)));
		if (recalculate) {
			payments.rebuildFor(expense);
		}
		return responses(userId, List.of(expense)).getFirst();
	}

	public void delete(long userId, long id) {
		expenses.delete(forUpdate(userId, id));
	}

	private Expense forUpdate(long userId, long id) {
		return expenses.findForUpdateByIdAndUser_Id(id, userId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
	}

	private PaymentMethod paymentMethod(long userId, Long id) {
		return id == null ? null : methods.requireForExpense(userId, id);
	}

	private void savePersons(long userId, Expense expense, List<Long> ids, List<ExpensePerson> existing) {
		// 기존 연결을 유지하면 숨긴 사람을 그대로 둘 수 있고, 받을 금액과 받은 날짜도 보존된다.
		var added = new HashSet<>(ids);
		for (var link : existing) {
			if (!added.remove(link.getPerson().getId())) {
				companions.delete(link);
			}
		}
		for (var person : persons.requireForExpense(userId, List.copyOf(added))) {
			companions.save(new ExpensePerson(expense, person));
		}
	}

	private List<ExpenseResponse> responses(long userId, List<Expense> items) {
		if (items.isEmpty()) {
			return List.of();
		}
		// 두 컬렉션을 별도로 일괄 조회해 사람 수와 회차 수의 곱만큼 행이 늘어나지 않게 한다.
		var ids = items.stream().map(Expense::getId).toList();
		var people = companions.findForExpenses(userId, ids).stream().collect(Collectors.groupingBy(
				link -> link.getExpense().getId(), Collectors.mapping(ExpensePerson::getPerson, Collectors.toList())));
		var schedules = payments.forExpenses(userId, ids);
		return items.stream().map(expense -> ExpenseResponse.from(expense,
				people.getOrDefault(expense.getId(), List.of()), schedules.getOrDefault(expense.getId(), List.of()))).toList();
	}
}
