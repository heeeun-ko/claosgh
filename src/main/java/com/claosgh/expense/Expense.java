package com.claosgh.expense;

import java.time.LocalDate;

import com.claosgh.cardpayment.InstallmentPlan;
import com.claosgh.category.Category;
import com.claosgh.global.BaseEntity;
import com.claosgh.paymentmethod.PaymentMethod;
import com.claosgh.user.User;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.ColumnDefault;

import static com.claosgh.global.DomainChecks.require;
import static com.claosgh.global.DomainChecks.requireField;
import static com.claosgh.global.DomainChecks.requiredText;

@Getter
@Entity
@Table(name = "expense",
		indexes = {
				@Index(name = "idx_expense_user_used_date", columnList = "user_id, used_date"),
				@Index(name = "idx_expense_payment_method_used_date", columnList = "payment_method_id, used_date")
		},
		check = {
				@CheckConstraint(name = "ck_expense_installment_months", constraint = "installment_months between 1 and 36"),
				@CheckConstraint(name = "ck_expense_amount", constraint = "amount >= installment_months"),
				@CheckConstraint(name = "ck_expense_my_amount", constraint = "my_amount between 0 and amount"),
				@CheckConstraint(name = "ck_expense_installment_method",
						constraint = "installment_months = 1 or payment_method_id is not null")
		})
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Expense extends BaseEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_expense_user"))
	private User user;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "category_id", nullable = false, foreignKey = @ForeignKey(name = "fk_expense_category"))
	private Category category;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "payment_method_id", foreignKey = @ForeignKey(name = "fk_expense_payment_method"))
	private PaymentMethod paymentMethod;

	@Column(nullable = false)
	private String title;

	@Column(nullable = false)
	private long amount;

	@Column(name = "my_amount", nullable = false)
	private long myAmount;

	@Column(name = "used_date", nullable = false)
	private LocalDate usedDate;

	@ColumnDefault("1")
	@Column(name = "installment_months", nullable = false)
	private int installmentMonths;

	@ColumnDefault("false")
	@Column(name = "performance_excluded", nullable = false)
	private boolean performanceExcluded;

	@Column(columnDefinition = "text")
	private String memo;

	public Expense(User user, Category category, PaymentMethod paymentMethod, String title, long amount,
			LocalDate usedDate, int installmentMonths, boolean performanceExcluded, String memo) {
		require(user != null);
		this.user = user;
		revise(category, paymentMethod, title, amount, usedDate, installmentMonths, performanceExcluded, memo);
	}

	/** 회차를 다시 계산해야 하는 변경인지 반환한다. */
	public boolean revise(Category category, PaymentMethod paymentMethod, String title, long amount,
			LocalDate usedDate, int installmentMonths, boolean performanceExcluded, String memo) {
		require(category != null && usedDate != null);
		if (!sameSetting(this.category, category)) {
			category.requireForNewExpense(user);
		}
		boolean methodChanged = !sameSetting(this.paymentMethod, paymentMethod);
		if (methodChanged && paymentMethod != null) {
			paymentMethod.requireForNewExpense(user);
		}
		var plan = new InstallmentPlan(amount, installmentMonths);
		requireField(plan.months() == 1 || (paymentMethod != null && paymentMethod.supportsInstallments()),
				"installmentMonths", "신용카드만 할부로 결제할 수 있습니다.");
		boolean recalculate = methodChanged || this.amount != amount || !usedDate.equals(this.usedDate)
				|| this.installmentMonths != installmentMonths;

		this.title = requiredText(title);
		this.category = category;
		this.paymentMethod = paymentMethod;
		this.amount = plan.amount();
		this.myAmount = amount;
		this.usedDate = usedDate;
		this.installmentMonths = plan.months();
		this.performanceExcluded = performanceExcluded;
		this.memo = memo;
		return recalculate;
	}

	private static boolean sameSetting(BaseEntity current, BaseEntity selected) {
		return current == selected || (current != null && selected != null && current.getId() != null
				&& current.getId().equals(selected.getId()));
	}

	public boolean hasCardPayments() {
		return paymentMethod != null && paymentMethod.supportsInstallments();
	}

	public void requireCardPayment(int installmentNo) {
		require(hasCardPayments());
		require(installmentNo >= 1 && installmentNo <= installmentMonths);
	}
}
