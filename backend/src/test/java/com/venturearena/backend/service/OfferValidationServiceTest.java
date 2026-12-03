package com.venturearena.backend.service;

import com.venturearena.backend.entity.Offer;
import com.venturearena.backend.enums.OfferStatus;
import com.venturearena.backend.exception.BusinessValidationException;
import com.venturearena.backend.exception.InvalidStateTransitionException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class OfferValidationServiceTest {

    private OfferValidationService validationService;

    @BeforeEach
    void setUp() {
        validationService = new OfferValidationService(new FinancialCalculationService());
    }

    @Test
    @DisplayName("Validates and computes consistent offer terms from pre-money valuation")
    void shouldValidateAndResolveTermsFromPreMoney() {
        OfferValidationService.ResolvedOfferTerms terms = validationService.validateAndResolveOfferTerms(
                new BigDecimal("10000000"),
                new BigDecimal("40000000"),
                null,
                new BigDecimal("2.5"),
                new BigDecimal("15000000"),
                LocalDateTime.now().plusDays(2)
        );

        assertEquals(0, terms.postMoneyValuation().compareTo(new BigDecimal("50000000.00")));
        assertEquals(0, terms.equityPercentage().compareTo(new BigDecimal("20.0000")));
        assertEquals(0, terms.royaltyPercentage().compareTo(new BigDecimal("2.5000")));
        assertEquals(0, terms.royaltyCap().compareTo(new BigDecimal("15000000.00")));
    }

    @Test
    @DisplayName("Validates and computes implied pre-money valuation from equity percentage")
    void shouldResolvePreMoneyFromEquity() {
        OfferValidationService.ResolvedOfferTerms terms = validationService.validateAndResolveOfferTerms(
                new BigDecimal("10000000"),
                null,
                new BigDecimal("20"),
                null,
                null,
                LocalDateTime.now().plusHours(12)
        );

        assertEquals(0, terms.preMoneyValuation().compareTo(new BigDecimal("40000000.00")));
        assertEquals(0, terms.postMoneyValuation().compareTo(new BigDecimal("50000000.00")));
    }

    @Test
    @DisplayName("Rejects past deadlines, negative royalty cap, inconsistent equity, and non-positive investment")
    void shouldRejectInvalidOfferInputs() {
        LocalDateTime future = LocalDateTime.now().plusDays(1);
        LocalDateTime past = LocalDateTime.now().minusMinutes(5);

        assertThrows(BusinessValidationException.class, () -> validationService.validateAndResolveOfferTerms(
                BigDecimal.ZERO, new BigDecimal("40000000"), null, null, null, future));
        assertThrows(BusinessValidationException.class, () -> validationService.validateAndResolveOfferTerms(
                new BigDecimal("10000000"), new BigDecimal("-1"), null, null, null, future));
        assertThrows(BusinessValidationException.class, () -> validationService.validateAndResolveOfferTerms(
                new BigDecimal("10000000"), new BigDecimal("40000000"), new BigDecimal("35"), null, null, future));
        assertThrows(BusinessValidationException.class, () -> validationService.validateAndResolveOfferTerms(
                new BigDecimal("10000000"), new BigDecimal("40000000"), null, new BigDecimal("110"), null, future));
        assertThrows(BusinessValidationException.class, () -> validationService.validateAndResolveOfferTerms(
                new BigDecimal("10000000"), new BigDecimal("40000000"), null, new BigDecimal("5"), new BigDecimal("-500"), future));
        assertThrows(BusinessValidationException.class, () -> validationService.validateAndResolveOfferTerms(
                new BigDecimal("10000000"), new BigDecimal("40000000"), null, null, null, past));
    }

    @Test
    @DisplayName("Prevents accepting expired, rejected, or duplicate offers and prevents invalid counteroffers")
    void shouldEnforceOfferStateTransitions() {
        Offer expiredOffer = new Offer();
        expiredOffer.setStatus(OfferStatus.PENDING);
        expiredOffer.setDeadline(LocalDateTime.now().minusMinutes(1));
        assertThrows(InvalidStateTransitionException.class, () -> validationService.validateCanAccept(expiredOffer, false));
        assertThrows(InvalidStateTransitionException.class, () -> validationService.validateCanCounter(expiredOffer));

        Offer rejectedOffer = new Offer();
        rejectedOffer.setStatus(OfferStatus.REJECTED);
        rejectedOffer.setDeadline(LocalDateTime.now().plusDays(1));
        assertThrows(InvalidStateTransitionException.class, () -> validationService.validateCanAccept(rejectedOffer, false));

        Offer validOffer = new Offer();
        validOffer.setStatus(OfferStatus.PENDING);
        validOffer.setDeadline(LocalDateTime.now().plusDays(1));
        assertThrows(InvalidStateTransitionException.class, () -> validationService.validateCanAccept(validOffer, true));
    }
}
