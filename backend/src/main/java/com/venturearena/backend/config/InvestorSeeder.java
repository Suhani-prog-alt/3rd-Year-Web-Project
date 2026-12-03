package com.venturearena.backend.config;

import com.venturearena.backend.entity.InvestorPersona;
import com.venturearena.backend.repository.InvestorPersonaRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class InvestorSeeder {

    @Bean
    CommandLineRunner seedInvestors(InvestorPersonaRepository investorPersonaRepository) {
        return args -> {
            if (investorPersonaRepository.count() == 0) {
                investorPersonaRepository.saveAll(List.of(
                        new InvestorPersona(
                                "Aarav Mehta",
                                "SaaS & Enterprise AI",
                                "Analytical, unit-economics focused, scrutinizes churn and ARR growth",
                                "Net dollar retention, gross margin, CAC payback period, enterprise defensibility"
                        ),
                        new InvestorPersona(
                                "Priya Nair",
                                "FinTech & Marketplaces",
                                "Pragmatic, compliance-aware, focused on liquidity and take-rate dynamics",
                                "Take rate, regulatory moat, unit contribution margin, fraud/risk controls"
                        ),
                        new InvestorPersona(
                                "Vikram Singhania",
                                "DeepTech & Industrial",
                                "Direct, IP-focused, evaluates engineering complexity and capital efficiency",
                                "Patent/IP moat, R&D milestones, manufacturing scalability, gross margin roadmap"
                        ),
                        new InvestorPersona(
                                "Ananya Kapoor",
                                "D2C & Consumer Brands",
                                "Brand-savvy, customer-obsessed, focuses on repeat purchase and distribution",
                                "Repeat order rate, LTV/CAC ratio, channel mix, brand differentiation"
                        ),
                        new InvestorPersona(
                                "Rohan Deshmukh",
                                "Growth & Impact Ventures",
                                "Strategic, long-term thinker, prioritizes market timing and founder grit",
                                "TAM expansion, founder-market fit, execution velocity, capital allocation"
                        )
                ));
            }
        };
    }
}
