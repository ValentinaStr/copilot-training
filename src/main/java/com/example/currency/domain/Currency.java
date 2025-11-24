package com.example.currency.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.ToString;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "currencies")
@ToString
@EqualsAndHashCode(of = "code")
@NoArgsConstructor
@Getter
@Setter
public class Currency {

    @Id
    @Column(length = 3, nullable = false, unique = true)
    private String code;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    // Lombok @Getter/@Setter applied
}
