package com.claosgh.card;

import java.time.Clock;
import java.time.YearMonth;
import java.util.List;

import com.claosgh.card.CardSummaryRepository.CardRow;
import com.claosgh.card.dto.CardSummaryResponse;
import com.claosgh.card.dto.CardSummaryResponse.CardItem;
import com.claosgh.card.dto.CardSummaryResponse.MonthlyDue;
import com.claosgh.card.dto.CardSummaryResponse.UpcomingFee;
import com.claosgh.paymentmethod.AnnualFee;
import com.claosgh.paymentmethod.AnnualFeeCalculator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CardSummaryService {

	private final CardSummaryRepository cards;
	private final AnnualFeeCalculator fees;

	public CardSummaryService(CardSummaryRepository cards, Clock clock) {
		this.cards = cards;
		this.fees = new AnnualFeeCalculator(clock);
	}

	public CardSummaryResponse summary(long userId, YearMonth month) {
		var next = month.plusMonths(1);
		var rows = cards.summarize(userId, month.atDay(1), next.atDay(1), next.atEndOfMonth());
		if (rows.isEmpty()) {
			return new CardSummaryResponse(month.toString(), 0, 0, List.of());
		}
		var totals = rows.getFirst();
		return new CardSummaryResponse(month.toString(), totals.getTotalThisMonth(), totals.getTotalNextMonth(),
				rows.stream().map(this::cardItem).toList());
	}

	private CardItem cardItem(CardRow row) {
		var card = row.getCard();
		var performance = CardPerformance.calculate(row.getUsedAmount(), card.getPerformanceTarget(), card.getPerformanceBenefit());
		var current = row.getThisAmount() == null ? null : new MonthlyDue(row.getThisAmount(), row.getThisDate());
		var next = row.getNextAmount() == null ? null : new MonthlyDue(row.getNextAmount(), row.getNextDate());
		return new CardItem(card.getId(), card.getName(), card.getType(), performance, current, next, upcoming(card.getAnnualFee()));
	}

	private UpcomingFee upcoming(AnnualFee fee) {
		if (fee == null) {
			return null;
		}
		var charge = fees.nextCharge(fee);
		return new UpcomingFee(fee.amount(), charge.nextDate(), charge.daysLeft());
	}
}
