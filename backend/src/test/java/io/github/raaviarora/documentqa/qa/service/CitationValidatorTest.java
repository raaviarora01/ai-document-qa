package io.github.raaviarora.documentqa.qa.service;

import io.github.raaviarora.documentqa.qa.dto.SourceReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class CitationValidatorTest {

    private CitationValidator citationValidator;
    private List<SourceReference> sources;

    @BeforeEach
    void setUp(){
        citationValidator = new CitationValidator();

        sources = List.of(
                new SourceReference(1, 4,  2, "JWT is a signed token", 0.91f),
                new SourceReference(2,8,4, "JWT contains claims.", 0.82f),
                new SourceReference(3, 10, 5, "JWT has three sections.", 0.75f)
        );
    }

    @Test
    void shouldExtractUniqueCitationNumbers(){
        String answer = "JWT is a token [1]. "
                + "It contains claims [2]. "
                + "It can be signed [1].";

        Set<Integer> citations = citationValidator.extractCitationNumbers(answer);

        assertEquals(Set.of(1, 2), citations);
    }

    @Test
    void shouldAcceptValidCitations(){
        String answer = "JWT is a signed token [1] "
                + "and contains claims [2].";

        assertTrue(citationValidator.isValid(answer, sources));
    }

    @Test
    void shouldRejectUnknownCitationNumber(){
        String answer = "JWT is a signed token [1] "
                + "and encrypts data [7].";

        assertFalse(citationValidator.isValid(answer, sources));
    }

    @Test
    void shouldRejectAnswerWithoutCitations(){
        String answer = "JWT is a signed token";

        assertFalse(citationValidator.isValid(answer, sources));
    }

    @Test
    void shouldReturnOnlyCitedSources(){
        String answer = "JWT is a signed token [1] "
                + "and has three sections [3].";

        List<SourceReference> citedSources = citationValidator.getCitedSources(answer, sources);

        assertEquals(2, citedSources.size());
        assertEquals(1, citedSources.get(0).citationNumber());
        assertEquals(3, citedSources.get(1).citationNumber());
    }

    @Test
    void shouldRejectEmptyAnswer(){
        assertFalse(citationValidator.isValid("", sources));
    }
}
