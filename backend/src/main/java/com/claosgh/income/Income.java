package com.claosgh.income;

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
import static com.claosgh.global.DomainChecks.require;
import static com.claosgh.global.DomainChecks.requireField;
import static com.claosgh.global.DomainChecks.requiredText;
import static com.claosgh.global.OrderedSetting.sameSetting;

@Getter
@Entity
@Table(name = "income",
		indexes = @Index(name = "idx_income_user_received_date", columnList = "user_id, received_date"),
		check = @CheckConstraint(name = "ck_income_amount", constraint = "amount > 0"))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Income extends BaseEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_income_user"))
	private User user;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "category_id", nullable = false, foreignKey = @ForeignKey(name = "fk_income_category"))
	private Category category;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "payment_method_id", foreignKey = @ForeignKey(name = "fk_income_payment_method"))
	private PaymentMethod paymentMethod;

	@Column(nullable = false)
	private String title;

	@Column(nullable = false)
	private long amount;

	@Column(name = "received_date", nullable = false)
	private LocalDate receivedDate;

	@Column(columnDefinition = "text")
	private String memo;

	public Income(User user, Category category, PaymentMethod paymentMethod, String title, long amount,
			LocalDate receivedDate, String memo) {
		require(user != null);
		this.user = user;
		revise(category, paymentMethod, title, amount, receivedDate, memo);
	}

	public void revise(Category category, PaymentMethod paymentMethod, String title, long amount,
			LocalDate receivedDate, String memo) {
		require(category != null && receivedDate != null);
		requireField(amount > 0, "amount", "수입 금액은 1원 이상이어야 합니다.");
		if (!sameSetting(this.category, category)) {
			category.requireForNewIncome(user);
		}
		if (paymentMethod != null && !sameSetting(this.paymentMethod, paymentMethod)) {
			paymentMethod.requireForNewIncome(user);
		}
		this.title = requiredText(title).strip();
		this.category = category;
		this.paymentMethod = paymentMethod;
		this.amount = amount;
		this.receivedDate = receivedDate;
		this.memo = memo;
	}
}
