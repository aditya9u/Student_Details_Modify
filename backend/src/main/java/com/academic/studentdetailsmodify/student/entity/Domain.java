package com.academic.studentdetailsmodify.student.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "domains")
public class Domain {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "domain_id")
    private Long id;

    @Column(nullable = false, length = 100)
    private String program;

    @Column(length = 20)
    private String batch;

    private Integer capacity;

    @Column(length = 255)
    private String qualification;

    protected Domain() {
    }

    public Long getId() {
        return id;
    }

    public String getProgram() {
        return program;
    }

    public String getBatch() {
        return batch;
    }
}
