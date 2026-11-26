package io.github.raaviarora.documentqa.qa.service;

import io.github.raaviarora.documentqa.qa.dto.SourceReference;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Component
public class CitationValidator {

    private static final Pattern CITATION_PATTERN =
            Pattern.compile("\\[(\\d+)]");

    public Set<Integer> extractCitationNumbers(String answer){
        Set<Integer> citationNumbers = new HashSet<>();

        if(answer == null || answer.isBlank()){
            return citationNumbers;
        }

        Matcher matcher = CITATION_PATTERN.matcher(answer);

        while(matcher.find()) {
            try {
                citationNumbers.add(Integer.parseInt(matcher.group(1)));
            } catch (NumberFormatException e) {
                // Invalid or excessively large citation number
                citationNumbers.add(-1);
            }
        }

        return citationNumbers;
    }

    public boolean isValid(String answer, List<SourceReference> sources) {
        Set<Integer> citedNumbers = extractCitationNumbers(answer);

        if(citedNumbers.isEmpty()) {
            return false;
        }

        Set<Integer> validNumbers = sources.stream()
                .map(SourceReference::citationNumber)
                .collect(Collectors.toSet());

        return validNumbers.containsAll(citedNumbers);
    }

    public List<SourceReference> getCitedSources(String answer, List<SourceReference> sources) {
        Set<Integer> citedNumbers = extractCitationNumbers(answer);

        return sources.stream()
                .filter(source -> citedNumbers.contains(source.citationNumber()))
                .toList();
    }
}
