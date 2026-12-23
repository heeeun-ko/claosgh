package com.claosgh.expense;

import java.time.LocalDate;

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
		require(user != null && category != null && usedDate != null);
		category.requireForNewExpense(user);
		if (paymentMethod != null) {
			paymentMethod.requireForNewExpense(user);
		}
		require(installmentMonths >= 1 && installmentMonths <= 36 && amount >= installmentMonths);
		require(installmentMonths == 1 || (paymentMethod != null && paymentMethod.supportsInstallments()));

		this.user = user;
		this.category = category;
		this.paymentMethod = paymentMethod;
		this.title = requiredText(title);
		this.amount = amount;
		this.myAmount = amount;
		this.usedDate = usedDate;
		this.installmentMonths = installmentMonths;
		this.performanceExcluded = performanceExcluded;
		this.memo = memo;
	}

	public void requireCardPayment(int installmentNo) {
		require(paymentMethod != null && paymentMethod.supportsInstallments());
		require(installmentNo >= 1 && installmentNo <= installmentMonths);
	}
}
