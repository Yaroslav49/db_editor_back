package ru.db_editor.model.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.Setter;

@Entity
@jakarta.persistence.Table(name = "relationship")
@Getter
@Setter
public class Relationship {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    private String name;

    @ManyToOne
    @JoinColumn(name = "cardinality_id")
    private Cardinality cardinality;

    @ManyToOne
    @JoinColumn(name = "on_delete_option_id")
    private TypeOption onDeleteOption;

    @ManyToOne
    @JoinColumn(name = "on_update_option_id")
    private TypeOption onUpdateOption;
}
