package com.claosgh.paymentmethod;

import com.claosgh.global.OrderedSetting;
import com.claosgh.user.User;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import static com.claosgh.global.DomainChecks.require;
import static com.claosgh.global.DomainChecks.requireField;
import static com.claosgh.global.DomainChecks.requiredText;

@Getter
@Entity
@Table(name = "payment_method", check = {
		@CheckConstraint(name = "ck_payment_method_cycle", constraint = """
				(type = 'CREDIT'
					and closing_day is not null and closing_day between 1 and 31
					and payment_day is not null and payment_day between 1 and 31
					and payment_month_offset is not null and payment_month_offset between 0 and 2
					and (payment_month_offset <> 0 or payment_day > closing_day))
				or (type <> 'CREDIT' and closing_day is null and payment_day is null and payment_month_offset is null)
				"""),
		@CheckConstraint(name = "ck_payment_method_annual_fee", constraint = """
				(annual_fee is null and annual_fee_month is null and annual_fee_day is null)
				or (type in ('CREDIT', 'DEBIT') and annual_fee is not null and annual_fee >= 0
					and annual_fee_month is not null and annual_fee_month between 1 and 12
					and annual_fee_day is not null and annual_fee_day between 1 and 31)
				"""),
		@CheckConstraint(name = "ck_payment_method_performance",
				constraint = "performance_target is null or (type in ('CREDIT', 'DEBIT') and performance_target >= 0)")
})
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PaymentMethod extends OrderedSetting {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_payment_method_user"))
	private User user;

	@Column(nullable = false)
	private String name;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, updatable = false)
	private PaymentMethodType type;

	@Embedded
	private PaymentCycle paymentCycle;

	@Column(name = "performance_target")
	private Long performanceTarget;

	@Column(name = "performance_benefit", columnDefinition = "text")
	private String performanceBenefit;

	@Embedded
	private AnnualFee annualFee;

	public PaymentMethod(User user, String name, PaymentMethodType type, PaymentCycle paymentCycle,
			Long performanceTarget, String performanceBenefit, AnnualFee annualFee) {
		require(user != null);
		requireField(type != null, "type", "결제수단 종류를 입력해 주세요.");
		this.user = user;
		this.type = type;
		revise(name, type, paymentCycle, performanceTarget, performanceBenefit, annualFee);
	}

	public void revise(String name, PaymentMethodType requestedType, PaymentCycle paymentCycle,
			Long performanceTarget, String performanceBenefit, AnnualFee annualFee) {
		requireField(requestedType == null || type == requestedType, "type", "등록된 결제수단 종류는 변경할 수 없습니다.");
		if (type == PaymentMethodType.CREDIT) {
			requireField(paymentCycle != null, "closingDay", "신용카드는 마감일, 결제일, 결제월 차이가 필요합니다.");
		} else {
			requireField(paymentCycle == null, "closingDay", "결제 주기는 신용카드에만 설정할 수 있습니다.");
		}
		requireField(type.isCard() || performanceTarget == null, "performanceTarget", "실적 목표는 카드에만 설정할 수 있습니다.");
		requireField(type.isCard() || annualFee == null, "annualFee", "연회비는 카드에만 설정할 수 있습니다.");
		requireField(performanceTarget == null || performanceTarget >= 0, "performanceTarget", "실적 목표는 0원 이상이어야 합니다.");

		this.name = requiredText(name);
		this.paymentCycle = paymentCycle;
		this.performanceTarget = performanceTarget;
		this.performanceBenefit = performanceBenefit;
		this.annualFee = annualFee;
	}

	public boolean supportsInstallments() {
		return type == PaymentMethodType.CREDIT;
	}

	public void requireForNewExpense(User owner) {
		owner.requireSameUser(user);
		require(isActive());
	}

	public void requireForNewIncome(User owner) {
		owner.requireSameUser(user);
		requireField(isActive() && (type == PaymentMethodType.CASH || type == PaymentMethodType.TRANSFER),
				"paymentMethodId", "사용 중인 현금 또는 계좌이체를 선택해 주세요.");
	}
}
