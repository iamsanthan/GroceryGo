package com.grocerygo.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public final class Money {
    private final BigDecimal amount;
    private final String currency;

    public Money(BigDecimal amount, String currency) {
        this.amount = Objects.requireNonNull(amount).setScale(2, RoundingMode.HALF_UP);
        this.currency = Objects.requireNonNull(currency);
    }
    public static Money usd(double v)           { return new Money(BigDecimal.valueOf(v), "USD"); }
    public static Money usd(BigDecimal v)        { return new Money(v, "USD"); }
    public static Money zero()                   { return usd(0.0); }

    public BigDecimal getAmount() { return amount; }
    public String getCurrency()   { return currency; }

    public Money add(Money other) {
        if (!currency.equals(other.currency))
            throw new IllegalArgumentException("currency mismatch: " + currency + " vs " + other.currency);
        return new Money(amount.add(other.amount), currency);
    }
    public Money multiply(int qty) {
        if (qty < 0) throw new IllegalArgumentException("negative qty");
        return new Money(amount.multiply(BigDecimal.valueOf(qty)), currency);
    }
    public Money multiply(double factor) {
        return new Money(amount.multiply(BigDecimal.valueOf(factor)), currency);
    }
    public double doubleValue() { return amount.doubleValue(); }

    @Override public boolean equals(Object o) {
        if (!(o instanceof Money m)) return false;
        return amount.compareTo(m.amount) == 0 && currency.equals(m.currency);
    }
    @Override public int hashCode() { return Objects.hash(amount.stripTrailingZeros(), currency); }
    @Override public String toString() { return "$" + amount.toPlainString(); }
}
