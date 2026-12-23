package com.claosgh.user;

import java.time.LocalDate;

import com.claosgh.global.BaseEntity;
import com.claosgh.global.error.BusinessException;
import com.claosgh.global.error.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import static com.claosgh.global.DomainChecks.requiredText;

@Getter
@Entity
@Table(name = "users", uniqueConstraints = @UniqueConstraint(name = "uk_users_email", columnNames = "email"))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User extends BaseEntity {

	@Column(nullable = false)
	private String email;

	@Column(name = "password", nullable = false)
	private String passwordHash;

	@Column(nullable = false)
	private String name;

	private LocalDate birthday;

	public User(String email, String passwordHash, String name, LocalDate birthday) {
		this.email = requiredText(email);
		this.passwordHash = requiredText(passwordHash);
		this.name = requiredText(name);
		this.birthday = birthday;
	}

	public void requireSameUser(User owner) {
		if (this != owner && (getId() == null || !getId().equals(owner.getId()))) {
			throw new BusinessException(ErrorCode.NOT_FOUND);
		}
	}
}
