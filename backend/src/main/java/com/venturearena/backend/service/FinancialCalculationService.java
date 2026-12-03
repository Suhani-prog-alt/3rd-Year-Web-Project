package com.venturearena.backend.service;

import com.venturearena.backend.exception.BusinessValidationException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

@Service
public class FinancialCalculationService {

    public static final int CURRENCY_SCALE = 2;
    public static final int PERCENTAGE_SCALE = 4;
    private static final int INTERMEDIATE_SCALE = 12;
    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");
    private static final RoundingMode ROUNDING = RoundingMode.HALF_UP;

    /**
     * Post-money valuation = Pre-money valuation + Investment amount.
     */
    public BigDecimal calculatePostMoneyValuation(BigDecimal preMoneyValuation, BigDecimal investmentAmount) {
        validatePositive(preMoneyValuation, "Pre-money valuation");
        validatePositive(investmentAmount, "Investment amount");
        return preMoneyValuation.add(investmentAmount).setScale(CURRENCY_SCALE, ROUNDING);
    }

    /**
     * Equity percentage = (Investment amount / Post-money valuation) * 100.
     */
    public BigDecimal calculateEquityPercentage(BigDecimal investmentAmount, BigDecimal postMoneyValuation) {
        validatePositive(investmentAmount, "Investment amount");
        validatePositive(postMoneyValuation, "Post-money valuation");
        if (investmentAmount.compareTo(postMoneyValuation) > 0) {
            throw new BusinessValidationException("Investment amount cannot exceed post-money valuation");
        }
        return investmentAmount
                .divide(postMoneyValuation, INTERMEDIATE_SCALE, ROUNDING)
                .multiply(ONE_HUNDRED)
                .setScale(PERCENTAGE_SCALE, ROUNDING);
    }

    /**
     * Founder ownership = 100 - Equity percentage.
     */
    public BigDecimal calculateFounderOwnership(BigDecimal equityPercentage) {
        validatePercentage(equityPercentage, "Equity percentage", true);
        return ONE_HUNDRED.subtract(equityPercentage).setScale(PERCENTAGE_SCALE, ROUNDING);
    }

    /**
     * Implied pre-money valuation = (Investment amount / (Equity percentage / 100)) - Investment amount.
     */
    public BigDecimal calculatePreMoneyValuation(BigDecimal investmentAmount, BigDecimal equityPercentage) {
        validatePositive(investmentAmount, "Investment amount");
        validatePercentage(equityPercentage, "Equity percentage", false);

        BigDecimal equityFraction = equityPercentage.divide(ONE_HUNDRED, INTERMEDIATE_SCALE, ROUNDING);
        if (equityFraction.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessValidationException("Equity percentage must be greater than zero to derive pre-money valuation");
        }
        BigDecimal impliedPostMoney = investmentAmount.divide(equityFraction, MathContext.DECIMAL128);
        BigDecimal preMoney = impliedPostMoney.subtract(investmentAmount);
        if (preMoney.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessValidationException("Implied pre-money valuation cannot be negative");
        }
        return preMoney.setScale(CURRENCY_SCALE, ROUNDING);
    }

    /**
     * Royalty payment = Eligible revenue * Royalty percentage / 100.
     */
    public BigDecimal calculateRoyaltyPayment(BigDecimal eligibleRevenue, BigDecimal royaltyPercentage) {
        validateNonNegative(eligibleRevenue, "Eligible revenue");
        validatePercentage(royaltyPercentage, "Royalty percentage", true);
        return eligibleRevenue
                .multiply(royaltyPercentage)
                .divide(ONE_HUNDRED, CURRENCY_SCALE, ROUNDING);
    }

    /**
     * Remaining royalty cap = max(0, Royalty cap - Total royalty paid so far).
     */
    public BigDecimal calculateRemainingRoyaltyCap(BigDecimal royaltyCap, BigDecimal totalPaidSoFar) {
        validateNonNegative(royaltyCap, "Royalty cap");
        validateNonNegative(totalPaidSoFar, "Total royalty paid so far");
        BigDecimal remaining = royaltyCap.subtract(totalPaidSoFar);
        if (remaining.compareTo(BigDecimal.ZERO) < 0) {
            return BigDecimal.ZERO.setScale(CURRENCY_SCALE, ROUNDING);
        }
        return remaining.setScale(CURRENCY_SCALE, ROUNDING);
    }

    /**
     * Total royalty payout from total eligible revenue, enforced never to exceed the agreed royalty cap.
     */
    public BigDecimal calculateTotalRoyaltyPayout(
            BigDecimal totalEligibleRevenue,
            BigDecimal royaltyPercentage,
            BigDecimal royaltyCap) {
        BigDecimal uncapped = calculateRoyaltyPayment(totalEligibleRevenue, royaltyPercentage);
        if (royaltyCap == null) {
            return uncapped;
        }
        validateNonNegative(royaltyCap, "Royalty cap");
        return uncapped.min(royaltyCap).setScale(CURRENCY_SCALE, ROUNDING);
    }

    /**
     * Cumulative royalty payout after adding a period's eligible revenue payment, capped at royaltyCap.
     */
    public BigDecimal calculateTotalRoyaltyPayout(
            BigDecimal previousRoyaltyPaid,
            BigDecimal periodEligibleRevenue,
            BigDecimal royaltyPercentage,
            BigDecimal royaltyCap) {
        validateNonNegative(previousRoyaltyPaid, "Previous royalty paid");
        BigDecimal periodPayment = calculateRoyaltyPayment(periodEligibleRevenue, royaltyPercentage);
        BigDecimal cumulative = previousRoyaltyPaid.add(periodPayment);
        if (royaltyCap == null) {
            return cumulative.setScale(CURRENCY_SCALE, ROUNDING);
        }
        validateNonNegative(royaltyCap, "Royalty cap");
        return cumulative.min(royaltyCap).setScale(CURRENCY_SCALE, ROUNDING);
    }

    public com.venturearena.backend.dto.FinancialPreviewResponse previewCalculations(
            com.venturearena.backend.dto.FinancialPreviewRequest request) {
        if (request == null) {
            throw new BusinessValidationException("Financial preview request cannot be null");
        }

        BigDecimal preMoney = request.preMoneyValuation();
        BigDecimal postMoney = null;
        BigDecimal equity = request.equityPercentage();
        BigDecimal founderOwnership = null;

        if (request.investmentAmount() != null && preMoney != null) {
            postMoney = calculatePostMoneyValuation(preMoney, request.investmentAmount());
            equity = calculateEquityPercentage(request.investmentAmount(), postMoney);
            founderOwnership = calculateFounderOwnership(equity);
        } else if (request.investmentAmount() != null && equity != null) {
            preMoney = calculatePreMoneyValuation(request.investmentAmount(), equity);
            postMoney = calculatePostMoneyValuation(preMoney, request.investmentAmount());
            founderOwnership = calculateFounderOwnership(equity);
        } else if (equity != null) {
            founderOwnership = calculateFounderOwnership(equity);
        }

        BigDecimal royaltyPayment = null;
        BigDecimal remainingCap = null;
        BigDecimal cappedTotal = null;

        if (request.eligibleRevenue() != null && request.royaltyPercentage() != null) {
            royaltyPayment = calculateRoyaltyPayment(request.eligibleRevenue(), request.royaltyPercentage());
            if (request.royaltyCap() != null) {
                BigDecimal previousPaid = request.totalRoyaltyPaidSoFar() != null
                        ? request.totalRoyaltyPaidSoFar()
                        : BigDecimal.ZERO;
                cappedTotal = calculateTotalRoyaltyPayout(
                        previousPaid, request.eligibleRevenue(), request.royaltyPercentage(), request.royaltyCap());
                remainingCap = calculateRemainingRoyaltyCap(request.royaltyCap(), cappedTotal);
            }
        } else if (request.royaltyCap() != null && request.totalRoyaltyPaidSoFar() != null) {
            remainingCap = calculateRemainingRoyaltyCap(request.royaltyCap(), request.totalRoyaltyPaidSoFar());
        }

        return new com.venturearena.backend.dto.FinancialPreviewResponse(
                request.investmentAmount(),
                preMoney,
                postMoney,
                equity,
                founderOwnership,
                royaltyPayment,
                remainingCap,
                cappedTotal
        );
    }

    private void validatePositive(BigDecimal value, String fieldName) {
        if (value == null || value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessValidationException(fieldName + " must be greater than zero");
        }
    }

    private void validateNonNegative(BigDecimal value, String fieldName) {
        if (value == null || value.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessValidationException(fieldName + " must be non-negative");
        }
    }

    private void validatePercentage(BigDecimal value, String fieldName, boolean allowZero) {
        if (value == null) {
            throw new BusinessValidationException(fieldName + " is required");
        }
        int zeroComparison = value.compareTo(BigDecimal.ZERO);
        if (allowZero ? zeroComparison < 0 : zeroComparison <= 0) {
            throw new BusinessValidationException(
                    fieldName + (allowZero ? " must be non-negative" : " must be greater than zero"));
        }
        if (value.compareTo(ONE_HUNDRED) > 0) {
            throw new BusinessValidationException(fieldName + " cannot exceed 100%");
        }
    }
}
