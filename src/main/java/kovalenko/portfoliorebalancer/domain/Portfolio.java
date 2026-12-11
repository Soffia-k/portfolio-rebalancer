package kovalenko.portfoliorebalancer.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "portfolios")
public class Portfolio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "investor_id", nullable = false)
    private Investor investor;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "tolerance_band", nullable = false)
    private double toleranceBand;

    protected Portfolio() {
    }

    public Portfolio(Investor investor, String name, double toleranceBand) {
        this.investor = investor;
        this.name = name;
        this.toleranceBand = toleranceBand;
    }

    public Long getId() { return id; }
    public Investor getInvestor() { return investor; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public double getToleranceBand() { return toleranceBand; }
    public void setToleranceBand(double toleranceBand) { this.toleranceBand = toleranceBand; }
}