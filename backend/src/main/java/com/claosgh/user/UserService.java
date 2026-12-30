package com.claosgh.user;

import java.util.Optional;
import java.util.function.Supplier;
import com.claosgh.global.error.BusinessException;
import com.claosgh.global.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

	private final UserRepository users;

	public Optional<User> findById(long id) {
		return users.findById(id);
	}

	public User requireUser(long id) {
		return findById(id).orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));
	}

	@Transactional
	public User requireUserForUpdate(long id) {
		return users.findForUpdateById(id).orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));
	}

	public Optional<User> findByEmail(String email) {
		return users.findByEmail(email);
	}

	@Transactional
	public Optional<User> createFirstUser(Supplier<User> factory) {
		// 빈 테이블에는 잠글 행이 없으므로 최초 실행이 겹칠 때 테이블 단위로 생성 순서를 보장한다.
		users.lockForAccountCreation();
		if (users.count() != 0) {
			return Optional.empty();
		}
		return Optional.of(users.save(factory.get()));
	}

	@Transactional
	public User register(User user) {
		// 기존 UNIQUE 제약은 대소문자를 구분하므로 동시 가입도 검사와 저장을 한 순서로 처리한다.
		users.lockForAccountCreation();
		if (users.existsByEmailIgnoreCase(user.getEmail())) {
			throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
		}
		return users.save(user);
	}
}
