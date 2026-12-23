package com.claosgh.cardpayment;

import java.util.Optional;

import org.springframework.data.repository.Repository;

public interface CardPaymentRepository extends Repository<CardPayment, Long> {

	CardPayment save(CardPayment cardPayment);

	Optional<CardPayment> findByIdAndExpense_User_Id(Long id, Long userId);
}
