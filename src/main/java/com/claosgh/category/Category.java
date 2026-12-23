package com.claosgh.category;

import com.claosgh.global.BaseEntity;
import com.claosgh.user.User;
import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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

import static com.claosgh.global.DomainChecks.require;
import static com.claosgh.global.DomainChecks.requiredText;

@Getter
@Entity
@Table(name = "category",
		uniqueConstraints = @UniqueConstraint(name = "uk_category_user_type_name", columnNames = {"user_id", "type", "name"}),
		check = @CheckConstraint(name = "ck_category_color", constraint = "color ~ '^#[0-9A-Fa-f]{6}$'"))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Category extends BaseEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_category_user"))
	private User user;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private CategoryType type;

	@Column(nullable = false)
	private String name;

	@Column(nullable = false, length = 7)
	private String color;

	@Column(name = "sort_order", nullable = false)
	private int sortOrder;

	@ColumnDefault("true")
	@Column(nullable = false)
	private boolean active = true;

	public Category(User user, CategoryType type, String name, String color, int sortOrder) {
		require(user != null && type != null);
		this.user = user;
		this.type = type;
		revise(name, color, sortOrder);
	}

	public void revise(String name, String color, int sortOrder) {
		require(color != null && color.matches("#[0-9A-Fa-f]{6}"));
		this.name = requiredText(name);
		this.color = color;
		this.sortOrder = sortOrder;
	}

	public void changeActive(boolean active) {
		this.active = active;
	}

	public void requireForNewExpense(User owner) {
		owner.requireSameUser(user);
		require(active && type == CategoryType.EXPENSE);
	}
}
