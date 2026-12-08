package com.arcomputer.model;

/**
 * Glossary definition item stored in SQLite.
 */
public class GlossaryTerm {
    private final int id;
    private final String term;
    private final String category;
    private final String definition;
    private final String example;

    public GlossaryTerm(int id, String term, String category, String definition, String example) {
        this.id = id;
        this.term = term;
        this.category = category;
        this.definition = definition;
        this.example = example;
    }

    public int getId() { return id; }
    public String getTerm() { return term; }
    public String getCategory() { return category; }
    public String getDefinition() { return definition; }
    public String getExample() { return example; }
}
