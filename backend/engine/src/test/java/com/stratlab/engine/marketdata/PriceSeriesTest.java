package com.stratlab.engine.marketdata;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class PriceSeriesTest {

    private static final Bar MONDAY = bar(1);
    private static final Bar TUESDAY = bar(2);

    @Test
    void keepsBarsInOrder() {
        assertThat(new PriceSeries(List.of(MONDAY, TUESDAY)).bars()).containsExactly(MONDAY, TUESDAY);
    }

    @Test
    void rejectsEmptyRepeatedOrUnorderedDates() {
        assertThatIllegalArgumentException().isThrownBy(() -> new PriceSeries(List.of()));
        assertThatIllegalArgumentException().isThrownBy(() -> new PriceSeries(List.of(MONDAY, MONDAY)));
        assertThatIllegalArgumentException().isThrownBy(() -> new PriceSeries(List.of(TUESDAY, MONDAY)));
    }

    @Test
    void cannotBeChangedFromOutside() {
        List<Bar> source = new ArrayList<>(List.of(MONDAY));
        PriceSeries series = new PriceSeries(source);

        source.add(TUESDAY);

        assertThat(series.size()).isEqualTo(1);
        assertThatExceptionOfType(UnsupportedOperationException.class).isThrownBy(() -> series.bars().add(TUESDAY));
    }

    private static Bar bar(int dayOfMonth) {
        return new Bar(LocalDate.of(2024, 1, dayOfMonth), 10, 10, 10, 10, 1);
    }
}
