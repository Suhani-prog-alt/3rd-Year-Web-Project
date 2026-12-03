package com.venturearena.backend.service;

import com.venturearena.backend.entity.Offer;
import com.venturearena.backend.enums.OfferStatus;
import com.venturearena.backend.exception.BusinessValidationException;
import com.venturearena.backend.exception.InvalidStateTransitionException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
public class OfferValidationService {

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");
    private static final BigDecimal EQUITY_CONSISTENCY_TOLERANCE = new BigDecimal("0.05");

    private final FinancialCalculationService financialCalculationService;

    public OfferValidationService(FinancialCalculationService financialCalculationService) {
        this.financialCalculationService = financialCalculationService;
    }

    /**
     * Validates and resolves financial terms for a new offer or counteroffer.
     * Ensures investment, valuation, equity, royalty, and deadline rules hold.
     */
    public ResolvedOfferTerms validateAndResolveOfferTerms(
            BigDecimal investmentAmount,
            BigDecimal preMoneyValuation,
            BigDecimal equityPercentage,
            BigDecimal royaltyPercentage,
            BigDecimal royaltyCap,
            LocalDateTime deadline) {

        if (investmentAmount == null || investmentAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessValidationException("Investment amount must be positive");
        }

        if (preMoneyValuation == null && equityPercentage == null) {
            throw new BusinessValidationException("Either pre-money valuation or equity percentage must be provided");
        }

        BigDecimal resolvedPreMoney;
        BigDecimal resolvedPostMoney;
        BigDecimal resolvedEquity;

        if (preMoneyValuation != null) {
            if (preMoneyValuation.compareTo(BigDecimal.ZERO) <= 0) {
                throw new BusinessValidationException("Pre-money valuation must be positive");
            }
            resolvedPreMoney = preMoneyValuation.setScale(FinancialCalculationService.CURRENCY_SCALE, java.math.RoundingMode.HALF_UP);
            resolvedPostMoney = financialCalculationService.calculatePostMoneyValuation(resolvedPreMoney, investmentAmount);
            resolvedEquity = financialCalculationService.calculateEquityPercentage(investmentAmount, resolvedPostMoney);

            if (equityPercentage != null) {
                validateEquityBounds(equityPercentage);
                BigDecimal diff = resolvedEquity.subtract(equityPercentage).abs();
                if (diff.compareTo(EQUITY_CONSISTENCY_TOLERANCE) > 0) {
                    throw new BusinessValidationException(
                            "Provided equity percentage (" + equityPercentage + "%) is inconsistent with valuation math ("
                                    + resolvedEquity + "%)");
                }
            }
        } else {
            validateEquityBounds(equityPercentage);
            resolvedPreMoney = financialCalculationService.calculatePreMoneyValuation(investmentAmount, equityPercentage);
            if (resolvedPreMoney.compareTo(BigDecimal.ZERO) <= 0) {
                throw new BusinessValidationException("Implied pre-money valuation must be positive");
            }
            resolvedPostMoney = financialCalculationService.calculatePostMoneyValuation(resolvedPreMoney, investmentAmount);
            resolvedEquity = financialCalculationService.calculateEquityPercentage(investmentAmount, resolvedPostMoney);
        }

        if (royaltyPercentage != null) {
            if (royaltyPercentage.compareTo(BigDecimal.ZERO) < 0 || royaltyPercentage.compareTo(ONE_HUNDRED) > 0) {
                throw new BusinessValidationException("Royalty percentage must be between 0 and 100");
            }
        }

        if (royaltyCap != null && royaltyCap.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessValidationException("Royalty cap must be non-negative");
        }

        if (deadline == null || !deadline.isAfter(LocalDateTime.now())) {
            throw new BusinessValidationException("Offer deadline must be in the future");
        }

        return new ResolvedOfferTerms(
                investmentAmount.setScale(FinancialCalculationService.CURRENCY_SCALE, java.math.RoundingMode.HALF_UP),
                resolvedPreMoney,
                resolvedPostMoney,
                resolvedEquity,
                royaltyPercentage == null ? BigDecimal.ZERO.setScale(FinancialCalculationService.PERCENTAGE_SCALE, java.math.RoundingMode.HALF_UP)
                        : royaltyPercentage.setScale(FinancialCalculationService.PERCENTAGE_SCALE, java.math.RoundingMode.HALF_UP),
                royaltyCap == null ? null : royaltyCap.setScale(FinancialCalculationService.CURRENCY_SCALE, java.math.RoundingMode.HALF_UP)
        );
    }

    public void validateCanCounter(Offer existingOffer) {
        if (existingOffer == null) {
            throw new BusinessValidationException("Counteroffer must reference a valid existing offer");
        }
        if (existingOffer.getStatus() == OfferStatus.EXPIRED || isDeadlinePassed(existingOffer)) {
            throw new InvalidStateTransitionException("Cannot counter an expired offer");
        }
        if (existingOffer.getStatus() == OfferStatus.REJECTED) {
            throw new InvalidStateTransitionException("Cannot counter a rejected offer");
        }
        if (existingOffer.getStatus() == OfferStatus.ACCEPTED) {
            throw new InvalidStateTransitionException("Cannot counter an already accepted offer");
        }
        if (existingOffer.getStatus() == OfferStatus.COUNTERED) {
            throw new InvalidStateTransitionException("Offer has already been countered; counter the latest active offer");
        }
    }

    public void validateCanAccept(Offer offer, boolean pitchAlreadyHasAcceptedOffer) {
        if (offer == null) {
            throw new BusinessValidationException("Offer not found");
        }
        if (pitchAlreadyHasAcceptedOffer || offer.getStatus() == OfferStatus.ACCEPTED) {
            throw new InvalidStateTransitionException("A deal has already been accepted for this pitch");
        }
        if (offer.getStatus() == OfferStatus.REJECTED) {
            throw new InvalidStateTransitionException("Rejected offers cannot be accepted");
        }
        if (offer.getStatus() == OfferStatus.COUNTERED) {
            throw new InvalidStateTransitionException("Superseded/countered offers cannot be accepted; accept the active counteroffer");
        }
        if (offer.getStatus() == OfferStatus.EXPIRED || isDeadlinePassed(offer)) {
            throw new InvalidStateTransitionException("Expired offers cannot be accepted");
        }
        if (offer.getStatus() != OfferStatus.PENDING) {
            throw new InvalidStateTransitionException("Only pending offers can be accepted");
        }
    }

    public void validateCanReject(Offer offer) {
        if (offer == null) {
            throw new BusinessValidationException("Offer not found");
        }
        if (offer.getStatus() == OfferStatus.ACCEPTED) {
            throw new InvalidStateTransitionException("Accepted offers cannot be rejected");
        }
        if (offer.getStatus() == OfferStatus.REJECTED) {
            throw new InvalidStateTransitionException("Offer is already rejected");
        }
        if (offer.getStatus() == OfferStatus.COUNTERED) {
            throw new InvalidStateTransitionException("Countered offers cannot be rejected directly");
        }
        if (offer.getStatus() == OfferStatus.EXPIRED || isDeadlinePassed(offer)) {
            throw new InvalidStateTransitionException("Expired offers cannot be rejected");
        }
    }

    public boolean isDeadlinePassed(Offer offer) {
        return offer.getDeadline() != null && !offer.getDeadline().isAfter(LocalDateTime.now());
    }

    private void validateEquityBounds(BigDecimal equityPercentage) {
        if (equityPercentage == null
                || equityPercentage.compareTo(BigDecimal.ZERO) <= 0
                || equityPercentage.compareTo(ONE_HUNDRED) > 0) {
            throw new BusinessValidationException("Equity percentage must be greater than 0 and at most 100");
        }
    }

    public record ResolvedOfferTerms(
            BigDecimal investmentAmount,
            BigDecimal preMoneyValuation,
            BigDecimal postMoneyValuation,
            BigDecimal equityPercentage,
            BigDecimal royaltyPercentage,
            BigDecimal royaltyCap
    ) {
    }
}
