package com.exam.fullstackexam.member3;

import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class InvestorPersonas {
    private final List<InvestorPersona> personas = List.of(
        new InvestorPersona("meera", "Meera Rao", "unit economics and sustainable growth", "precise and practical"),
        new InvestorPersona("arjun", "Arjun Sen", "product differentiation and technology", "curious and analytical"),
        new InvestorPersona("zoya", "Zoya Merchant", "customer trust and distribution", "direct and empathetic"),
        new InvestorPersona("dev", "Dev Khanna", "operations and execution risk", "calm and skeptical"),
        new InvestorPersona("tara", "Tara Iyer", "social impact and long-term value", "constructive and thoughtful")
    );

    public List<InvestorPersona> all() {
        return personas;
    }

    public InvestorPersona get(String id) {
        return personas.stream().filter(persona -> persona.id().equals(id)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Unknown investor persona: " + id));
    }
}

