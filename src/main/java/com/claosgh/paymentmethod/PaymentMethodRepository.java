package com.claosgh.paymentmethod;

import java.util.Optional;

import org.springframework.data.repository.Repository;

public interface PaymentMethodRepository extends Repository<PaymentMethod, Long> {

	PaymentMethod save(PaymentMethod paymentMethod);

	Optional<PaymentMethod> findByIdAndUser_Id(Long id, Long userId);
}
