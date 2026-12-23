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
		users.lockForInitialization();
		if (users.count() != 0) {
			return Optional.empty();
		}
		return Optional.of(users.save(factory.get()));
	}
}
