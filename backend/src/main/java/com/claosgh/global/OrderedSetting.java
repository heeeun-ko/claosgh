package com.claosgh.global;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import com.claosgh.global.error.BusinessException;
import com.claosgh.global.error.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import org.hibernate.annotations.ColumnDefault;
import static com.claosgh.global.DomainChecks.requireField;

@Getter
@MappedSuperclass
public abstract class OrderedSetting extends BaseEntity {

	@Column(name = "sort_order", nullable = false)
	private int sortOrder;

	@ColumnDefault("true")
	@Column(nullable = false)
	private boolean active = true;

	public void changeActive(boolean active) {
		this.active = active;
	}

	protected void changeSortOrder(int sortOrder) {
		this.sortOrder = sortOrder;
	}

	public void appendAfter(int last) {
		requireField(last < Integer.MAX_VALUE, "sortOrder", "마지막 순서가 최댓값입니다. 순서를 먼저 변경해 주세요.");
		sortOrder = last + 1;
	}

	// 기록에 이미 연결된 설정은 숨긴 뒤에도 그대로 유지할 수 있다.
	public static <T extends OrderedSetting> boolean sameSetting(T current, T selected) {
		return current == selected || (current != null && selected != null && current.getId() != null
				&& current.getId().equals(selected.getId()));
	}

	// 등록 및 수입·지출 처리와 같은 잠금 순서를 사용하도록 ID 순으로 잠근 뒤 표시 순서를 구한다.
	public static void reorder(List<? extends OrderedSetting> locked, List<Long> ids) {
		requireField(new HashSet<>(ids).size() == ids.size(), "ids", "중복된 항목이 있습니다.");
		var activeById = new HashMap<Long, OrderedSetting>();
		for (var item : locked) {
			if (item.isActive()) {
				activeById.put(item.getId(), item);
			}
		}
		if (activeById.size() != ids.size() || !activeById.keySet().containsAll(ids)) {
			throw new BusinessException(ErrorCode.SETTINGS_CHANGED);
		}

		// 숨긴 항목의 자리를 유지하고, 기존에 같은 순서 값이 있더라도 결과가 유일하도록 번호를 매긴다.
		var slots = locked.stream().sorted(Comparator.comparingInt(OrderedSetting::getSortOrder)
				.thenComparing(OrderedSetting::getId)).toList();
		var requested = ids.iterator();
		int order = 1;
		for (OrderedSetting slot : slots) {
			OrderedSetting item = slot.isActive() ? activeById.get(requested.next()) : slot;
			item.changeSortOrder(order++);
		}
	}
}
