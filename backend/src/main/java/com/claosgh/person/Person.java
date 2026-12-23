package com.claosgh.person;

import com.claosgh.global.BaseEntity;
import com.claosgh.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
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
@Table(name = "person")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Person extends BaseEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_person_user"))
	private User user;

	@Column(nullable = false)
	private String name;

	@ColumnDefault("true")
	@Column(nullable = false)
	private boolean active = true;

	public Person(User user, String name) {
		require(user != null);
		this.user = user;
		rename(name);
	}

	public void rename(String name) {
		this.name = requiredText(name);
	}

	public void changeActive(boolean active) {
		this.active = active;
	}

	public void requireForNewExpense(User owner) {
		owner.requireSameUser(user);
		require(active);
	}
}
