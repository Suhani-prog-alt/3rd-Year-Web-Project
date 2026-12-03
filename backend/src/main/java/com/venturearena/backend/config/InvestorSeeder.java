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
                                "Ava Sterling",
                                "Consumer & brand builder",
                                "Direct, energetic, customer-obsessed operator backing memorable consumer brands",
                                "Brand differentiation, repeat purchase rate, distribution channels, customer love"
                        ),
                        new InvestorPersona(
                                "Marcus Chen",
                                "Technology & SaaS investor",
                                "Analytical, precise, product-led investor focused on scalable software and retention",
                                "Technical moat, net dollar retention, recurring revenue, scalability"
                        ),
                        new InvestorPersona(
                                "Priya Mehta",
                                "Impact & emerging markets",
                                "Thoughtful, mission-driven, collaborative investor focused on inclusive growth",
                                "Accessibility, measurable impact, emerging-market distribution, unit economics"
                        ),
                        new InvestorPersona(
                                "Daniel Brooks",
                                "Finance & growth strategist",
                                "Challenging, data-driven, pragmatic strategist focused on capital efficiency",
                                "Contribution margin, LTV/CAC ratio, payback period, path to profitability"
                        ),
                        new InvestorPersona(
                                "Sofia Laurent",
                                "Global expansion investor",
                                "Big-picture, strategic, ambitious operator backing international scale",
                                "Go-to-market partnerships, cross-border scalability, TAM expansion, leadership grit"
                        )
                ));
            }
        };
    }
}
