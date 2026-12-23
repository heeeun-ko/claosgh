package com.claosgh.cardpayment;

import java.time.LocalDate;

import com.claosgh.expense.Expense;
import com.claosgh.global.BaseEntity;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import static com.claosgh.global.DomainChecks.require;
import static com.claosgh.global.DomainChecks.requireField;

@Getter
@Entity
@Table(name = "card_payment",
		uniqueConstraints = @UniqueConstraint(name = "uk_card_payment_expense_installment",
				columnNames = {"expense_id", "installment_no"}),
		indexes = @Index(name = "idx_card_payment_due_date", columnList = "due_date"),
		check = {
				@CheckConstraint(name = "ck_card_payment_installment_no", constraint = "installment_no between 1 and 36"),
				@CheckConstraint(name = "ck_card_payment_amount", constraint = "amount > 0")
		})
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CardPayment extends BaseEntity {

	@OnDelete(action = OnDeleteAction.CASCADE)
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "expense_id", nullable = false, foreignKey = @ForeignKey(name = "fk_card_payment_expense"))
	private Expense expense;

	@Column(name = "installment_no", nullable = false)
	private int installmentNo;

	@Column(nullable = false)
	private long amount;

	@Column(name = "due_date", nullable = false)
	private LocalDate dueDate;

	public CardPayment(Expense expense, int installmentNo, long amount, LocalDate dueDate) {
		require(expense != null && dueDate != null && amount > 0);
		expense.requireCardPayment(installmentNo);
		this.expense = expense;
		this.installmentNo = installmentNo;
		this.amount = amount;
		this.dueDate = dueDate;
	}

	public void changeAmount(long amount) {
		requireField(amount > 0, "amount", "회차 금액은 1원 이상이어야 합니다.");
		this.amount = amount;
	}
}
