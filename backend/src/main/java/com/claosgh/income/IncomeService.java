package com.claosgh.income;

import java.time.LocalDate;
import java.util.List;
import com.claosgh.category.CategoryService;
import com.claosgh.global.error.BusinessException;
import com.claosgh.global.error.ErrorCode;
import com.claosgh.income.dto.IncomeRequest;
import com.claosgh.income.dto.IncomeResponse;
import com.claosgh.paymentmethod.PaymentMethodService;
import com.claosgh.user.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.claosgh.global.DomainChecks.requireWithinYear;

@Service
@RequiredArgsConstructor
@Transactional
public class IncomeService {

	private final IncomeRepository incomes;
	private final UserService users;
	private final CategoryService categories;
	private final PaymentMethodService methods;

	public IncomeResponse create(long userId, IncomeRequest request) {
		var income = new Income(users.requireUser(userId), categories.requireForEntry(userId, request.categoryId()),
				methods.forEntry(userId, request.paymentMethodId()), request.title(), request.amount(),
				request.receivedDate(), request.memo());
		return IncomeResponse.from(incomes.save(income));
	}

	@Transactional(readOnly = true)
	public List<IncomeResponse> list(long userId, LocalDate from, LocalDate to, Long categoryId, Long paymentMethodId) {
		requireWithinYear(from, to);
		return incomes.findInPeriod(userId, from, to, categoryId, paymentMethodId).stream()
				.map(IncomeResponse::from).toList();
	}

	@Transactional(readOnly = true)
	public IncomeResponse detail(long userId, long id) {
		return incomes.findByIdAndUser_Id(id, userId).map(IncomeResponse::from)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
	}

	public IncomeResponse update(long userId, long id, IncomeRequest request) {
		var income = forUpdate(userId, id);
		income.revise(categories.requireForEntry(userId, request.categoryId()),
				methods.forEntry(userId, request.paymentMethodId()), request.title(), request.amount(),
				request.receivedDate(), request.memo());
		return IncomeResponse.from(income);
	}

	public void delete(long userId, long id) {
		incomes.delete(forUpdate(userId, id));
	}

	private Income forUpdate(long userId, long id) {
		return incomes.findForUpdateByIdAndUser_Id(id, userId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
	}
}
