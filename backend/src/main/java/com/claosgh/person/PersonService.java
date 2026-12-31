package com.claosgh.person;

import java.util.List;
import com.claosgh.global.OrderedSetting;
import com.claosgh.global.error.BusinessException;
import com.claosgh.global.error.ErrorCode;
import com.claosgh.person.dto.PersonRequest;
import com.claosgh.person.dto.PersonResponse;
import com.claosgh.user.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class PersonService {

	private final PersonRepository persons;
	private final UserService users;

	@Transactional(readOnly = true)
	public List<PersonResponse> list(long userId, boolean includeInactive) {
		return persons.findSettings(userId, includeInactive).stream().map(PersonResponse::from).toList();
	}

	public List<Person> requireForExpense(long userId, List<Long> ids) {
		if (ids.isEmpty()) {
			return List.of();
		}
		var selected = persons.findByUser_IdAndIdInOrderById(userId, ids);
		if (selected.size() != ids.size()) {
			throw new BusinessException(ErrorCode.NOT_FOUND);
		}
		return selected;
	}

	public void reorder(long userId, List<Long> ids) {
		users.requireUserForUpdate(userId);
		OrderedSetting.reorder(persons.findAllByUser_IdOrderById(userId), ids);
	}

	public PersonResponse create(long userId, PersonRequest request) {
		var person = new Person(users.requireUserForUpdate(userId), request.name().strip());
		person.appendAfter(persons.maxSortOrder(userId));
		return PersonResponse.from(persons.save(person));
	}

	public PersonResponse update(long userId, long id, PersonRequest request) {
		var person = forUpdate(userId, id);
		person.rename(request.name().strip());
		return PersonResponse.from(person);
	}

	public PersonResponse changeActive(long userId, long id, boolean active) {
		var person = forUpdate(userId, id);
		person.changeActive(active);
		return PersonResponse.from(person);
	}

	public void delete(long userId, long id) {
		// 내역 저장과 같은 행을 잠가, 확인과 삭제 사이에 새 내역이 연결되지 않게 한다.
		var person = forUpdate(userId, id);
		if (persons.isUsed(id)) {
			throw new BusinessException(ErrorCode.SETTING_IN_USE);
		}
		persons.delete(person);
	}

	private Person forUpdate(long userId, long id) {
		return persons.findForUpdateByIdAndUser_Id(id, userId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
	}
}
