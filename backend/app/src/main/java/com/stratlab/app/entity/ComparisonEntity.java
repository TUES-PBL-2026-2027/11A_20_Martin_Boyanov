package com.stratlab.app.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.hibernate.annotations.Generated;

/** Сравнение на няколко backtest-а на един потребител. */
@Entity
@Table(name = "comparisons")
public class ComparisonEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", updatable = false)
    private UserEntity user;

    @Column(nullable = false)
    private String name;

    @Generated
    @Column(insertable = false, updatable = false)
    private Instant createdAt;

    /** Елементите се записват и изтриват заедно със сравнението. */
    @OneToMany(mappedBy = "comparison", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    private List<ComparisonItemEntity> items = new ArrayList<>();

    protected ComparisonEntity() {
    }

    public ComparisonEntity(UserEntity user, String name) {
        this.user = user;
        this.name = name;
    }

    /** Добавя backtest накрая. Редът определя и цвета в графиката. */
    public void add(BacktestEntity backtest) {
        items.add(new ComparisonItemEntity(this, backtest, items.size() + 1));
    }

    public Long getId() {
        return id;
    }

    public UserEntity getUser() {
        return user;
    }

    public String getName() {
        return name;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public List<ComparisonItemEntity> getItems() {
        return Collections.unmodifiableList(items);
    }
}
