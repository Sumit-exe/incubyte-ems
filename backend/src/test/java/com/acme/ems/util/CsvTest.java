package com.acme.ems.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class CsvTest {

    @Test
    void quotesOnlyWhatNeedsIt() {
        assertThat(Csv.row("Ben Hall", "Hall, Ben", "Ben \"B\" Hall", "two\nlines", null))
                .isEqualTo("Ben Hall,\"Hall, Ben\",\"Ben \"\"B\"\" Hall\",\"two\nlines\",\r\n");
    }

    @Test
    void textIsNeverRunAsAFormula() {
        assertThat(Csv.row("=1+1", "@SUM(A1)", "+44", "-x", new BigDecimal("-5.00")))
                .isEqualTo("'=1+1,'@SUM(A1),'+44,'-x,-5.00\r\n");
    }
}
