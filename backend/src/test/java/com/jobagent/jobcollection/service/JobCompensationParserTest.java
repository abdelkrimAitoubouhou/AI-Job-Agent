package com.jobagent.jobcollection.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class JobCompensationParserTest {

    @Test
    void parsesSalaryRangeAndCurrencySymbol() {
        JobCompensationParser.Compensation result =
            JobCompensationParser.parse("Compensation: $80,000 - $100,000 per year");

        assertNotNull(result);
        assertEquals(new BigDecimal("80000"), result.min());
        assertEquals(new BigDecimal("100000"), result.max());
        assertEquals("USD", result.currency());
    }

    @Test
    void parsesSingleSalaryAmount() {
        JobCompensationParser.Compensation result =
            JobCompensationParser.parse("Salary: EUR 4500 monthly");

        assertNotNull(result);
        assertEquals(new BigDecimal("4500"), result.min());
        assertNull(result.max());
        assertEquals("EUR", result.currency());
    }

    @Test
    void rejectsSalaryRangesWithMinimumAboveMaximum() {
        assertNull(JobCompensationParser.parse("Salary: USD 100000 - USD 80000"));
    }

    @Test
    void parsesCompactMoroccanSalaryRanges() {
        JobCompensationParser.Compensation result =
            JobCompensationParser.parse("Salary: DH 8k - DHS 12k monthly");

        assertNotNull(result);
        assertEquals(new BigDecimal("8000"), result.min());
        assertEquals(new BigDecimal("12000"), result.max());
        assertEquals("MAD", result.currency());
    }
}
