package com.stratlab.app.worker;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import org.junit.jupiter.api.Test;

class DecimalsTest {

    @Test
    void roundsToTheScaleOfTheColumn() {
        assertThat(Decimals.money(10.005)).isEqualByComparingTo("10.01");
        assertThat(Decimals.metric(-0.1234567)).isEqualByComparingTo("-0.123457");
        assertThat(Decimals.metric(null)).isNull();
    }

    @Test
    void rejectsNumbersThatDoNotFit() {
        assertThat(Decimals.metric(999_999.999999)).isEqualByComparingTo("999999.999999");
        assertThatExceptionOfType(JobFailedException.class).isThrownBy(() -> Decimals.metric(999_999.9999999));
        assertThatExceptionOfType(JobFailedException.class).isThrownBy(() -> Decimals.metric(-1e6));
        assertThatExceptionOfType(JobFailedException.class).isThrownBy(() -> Decimals.money(1e18));
    }
}
