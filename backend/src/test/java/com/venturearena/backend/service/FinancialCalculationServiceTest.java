package com.venturearena.backend.service;

import com.venturearena.backend.exception.BusinessValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class FinancialCalculationServiceTest {

    private FinancialCalculationService service;

    @BeforeEach
    void setUp() {
        service = new FinancialCalculationService();
    }

    @Test
    @DisplayName("Example test: 4 crore pre-money + 1 crore investment = 5 crore post-money, 20% equity, 80% founder ownership")
    void shouldCalculateValuationEquityAndFounderOwnershipAccurately() {
        BigDecimal preMoney = new BigDecimal("40000000"); // ₹4 crore
        BigDecimal investment = new BigDecimal("10000000"); // ₹1 crore

        BigDecimal postMoney = service.calculatePostMoneyValuation(preMoney, investment);
        BigDecimal equity = service.calculateEquityPercentage(investment, postMoney);
        BigDecimal founderOwnership = service.calculateFounderOwnership(equity);
        BigDecimal impliedPreMoney = service.calculatePreMoneyValuation(investment, equity);

        assertEquals(0, postMoney.compareTo(new BigDecimal("50000000.00")));
        assertEquals(0, equity.compareTo(new BigDecimal("20.0000")));
        assertEquals(0, founderOwnership.compareTo(new BigDecimal("80.0000")));
        assertEquals(0, impliedPreMoney.compareTo(new BigDecimal("40000000.00")));
    }

    @Test
    @DisplayName("Example test: 20,00,000 revenue at 5% royalty = 1,00,000 payment")
    void shouldCalculateRoyaltyPaymentAndCapEnforcement() {
        BigDecimal revenue = new BigDecimal("2000000");
        BigDecimal royaltyPct = new BigDecimal("5");

        BigDecimal payment = service.calculateRoyaltyPayment(revenue, royaltyPct);
        assertEquals(0, payment.compareTo(new BigDecimal("100000.00")));

        BigDecimal cap = new BigDecimal("1500000");
        BigDecimal remaining = service.calculateRemainingRoyaltyCap(cap, new BigDecimal("1200000"));
        assertEquals(0, remaining.compareTo(new BigDecimal("300000.00")));

        // Payout must never exceed agreed royalty cap
        BigDecimal cappedTotal = service.calculateTotalRoyaltyPayout(
                new BigDecimal("1450000"), revenue, royaltyPct, cap);
        assertEquals(0, cappedTotal.compareTo(cap));

        // Total from large revenue capped at cap
        BigDecimal totalFromHugeRevenue = service.calculateTotalRoyaltyPayout(
                new BigDecimal("100000000"), royaltyPct, cap);
        assertEquals(0, totalFromHugeRevenue.compareTo(cap));

        // Remaining cap never negative when paid equals/exceeds cap
        assertEquals(0, service.calculateRemainingRoyaltyCap(cap, new BigDecimal("2000000")).compareTo(BigDecimal.ZERO));
    }

    @Test
    @DisplayName("Handles repeating decimals and extreme large financial values with explicit rounding")
    void shouldHandleFractionalAndExtremeValues() {
        BigDecimal preMoney = new BigDecimal("200000000000.00");
        BigDecimal investment = new BigDecimal("100000000000.00");

        BigDecimal postMoney = service.calculatePostMoneyValuation(preMoney, investment);
        BigDecimal equity = service.calculateEquityPercentage(investment, postMoney);
        BigDecimal founderOwnership = service.calculateFounderOwnership(equity);

        assertEquals(0, postMoney.compareTo(new BigDecimal("300000000000.00")));
        assertEquals(new BigDecimal("33.3333"), equity);
        assertEquals(new BigDecimal("66.6667"), founderOwnership);
    }

    @Test
    @DisplayName("Rejects zero, negative, null, and invalid values to prevent division by zero or bad math")
    void shouldRejectZeroNegativeAndInvalidValues() {
        assertThrows(BusinessValidationException.class,
                () -> service.calculatePostMoneyValuation(BigDecimal.ZERO, new BigDecimal("1000")));
        assertThrows(BusinessValidationException.class,
                () -> service.calculatePostMoneyValuation(new BigDecimal("-100"), new BigDecimal("1000")));
        assertThrows(BusinessValidationException.class,
                () -> service.calculateEquityPercentage(new BigDecimal("1000"), BigDecimal.ZERO));
        assertThrows(BusinessValidationException.class,
                () -> service.calculateEquityPercentage(new BigDecimal("2000"), new BigDecimal("1000")));
        assertThrows(BusinessValidationException.class,
                () -> service.calculatePreMoneyValuation(new BigDecimal("1000"), BigDecimal.ZERO));
        assertThrows(BusinessValidationException.class,
                () -> service.calculatePreMoneyValuation(new BigDecimal("1000"), new BigDecimal("105")));
        assertThrows(BusinessValidationException.class,
                () -> service.calculateFounderOwnership(new BigDecimal("-1")));
        assertThrows(BusinessValidationException.class,
                () -> service.calculateFounderOwnership(new BigDecimal("101")));
        assertThrows(BusinessValidationException.class,
                () -> service.calculateRoyaltyPayment(new BigDecimal("-10"), new BigDecimal("5")));
        assertThrows(BusinessValidationException.class,
                () -> service.calculateRoyaltyPayment(new BigDecimal("1000"), new BigDecimal("105")));
        assertThrows(BusinessValidationException.class,
                () -> service.calculateRemainingRoyaltyCap(new BigDecimal("-1"), BigDecimal.ZERO));
    }
}
