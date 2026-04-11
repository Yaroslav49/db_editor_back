package ru.db_editor.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.Setter;

@Entity
@jakarta.persistence.Table(name = "attribute")
@Getter
@Setter
public class Attribute {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    private String name;

    @ManyToOne
    @JoinColumn(name = "table_id")
    private DbTable table;

    @ManyToOne
    @JoinColumn(name = "type_id")
    private DataType type;

    private Integer size;

    @Column(name = "is_pk")
    private Boolean isPk;

    private Boolean nullable;

    @Column(name = "is_unique")
    private Boolean unique;
}
