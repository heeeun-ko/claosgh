package com.claosgh.expense;

import java.time.LocalDate;

import com.claosgh.global.BaseEntity;
import com.claosgh.person.Person;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import static com.claosgh.global.DomainChecks.require;

@Getter
@Entity
@Table(name = "expense_person", uniqueConstraints = @UniqueConstraint(
		name = "uk_expense_person_expense_person", columnNames = {"expense_id", "person_id"}))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ExpensePerson extends BaseEntity {

	@OnDelete(action = OnDeleteAction.CASCADE)
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "expense_id", nullable = false, foreignKey = @ForeignKey(name = "fk_expense_person_expense"))
	private Expense expense;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "person_id", nullable = false, foreignKey = @ForeignKey(name = "fk_expense_person_person"))
	private Person person;

	@ColumnDefault("0")
	@Column(name = "receivable_amount", nullable = false)
	private long receivableAmount;

	@Column(name = "received_date")
	private LocalDate receivedDate;

	public ExpensePerson(Expense expense, Person person) {
		require(expense != null && person != null);
		person.requireForNewExpense(expense.getUser());
		this.expense = expense;
		this.person = person;
	}
}
