package com.arcomputer.model;

import java.awt.Color;

/**
 * Represents a computer hardware component stored in SQLite and rendered in 3D/AR.
 */
public class HardwareComponent {
    private int id;
    private String key;
    private String name;
    private String category;
    private String shortLabel;
    private String definition;
    private String beginnerSummary;
    private String mainPurpose;
    private String howItWorks;
    private String specifications;
    private String advancedSpecifications;
    private String realWorldApplications;
    private String advantages;
    private String relatedComponents;
    private String accentColorHex;
    private String modelFile;
    private float explodeX;
    private float explodeY;
    private float explodeZ;
    private int assemblyStep;

    public HardwareComponent() {
    }

    public HardwareComponent(int id, String key, String name, String category, String shortLabel,
                             String definition, String beginnerSummary, String mainPurpose,
                             String howItWorks, String specifications, String advancedSpecifications,
                             String realWorldApplications, String advantages, String relatedComponents,
                             String accentColorHex, String modelFile,
                             float explodeX, float explodeY, float explodeZ, int assemblyStep) {
        this.id = id;
        this.key = key;
        this.name = name;
        this.category = category;
        this.shortLabel = shortLabel;
        this.definition = definition;
        this.beginnerSummary = beginnerSummary;
        this.mainPurpose = mainPurpose;
        this.howItWorks = howItWorks;
        this.specifications = specifications;
        this.advancedSpecifications = advancedSpecifications;
        this.realWorldApplications = realWorldApplications;
        this.advantages = advantages;
        this.relatedComponents = relatedComponents;
        this.accentColorHex = accentColorHex;
        this.modelFile = modelFile;
        this.explodeX = explodeX;
        this.explodeY = explodeY;
        this.explodeZ = explodeZ;
        this.assemblyStep = assemblyStep;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getKey() { return key; }
    public void setKey(String key) { this.key = key; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getShortLabel() { return shortLabel; }
    public void setShortLabel(String shortLabel) { this.shortLabel = shortLabel; }

    public String getDefinition() { return definition; }
    public void setDefinition(String definition) { this.definition = definition; }

    public String getBeginnerSummary() { return beginnerSummary; }
    public void setBeginnerSummary(String beginnerSummary) { this.beginnerSummary = beginnerSummary; }

    public String getMainPurpose() { return mainPurpose; }
    public void setMainPurpose(String mainPurpose) { this.mainPurpose = mainPurpose; }

    public String getHowItWorks() { return howItWorks; }
    public void setHowItWorks(String howItWorks) { this.howItWorks = howItWorks; }

    public String getSpecifications() { return specifications; }
    public void setSpecifications(String specifications) { this.specifications = specifications; }

    public String getAdvancedSpecifications() { return advancedSpecifications; }
    public void setAdvancedSpecifications(String advancedSpecifications) { this.advancedSpecifications = advancedSpecifications; }

    public String getRealWorldApplications() { return realWorldApplications; }
    public void setRealWorldApplications(String realWorldApplications) { this.realWorldApplications = realWorldApplications; }

    public String getAdvantages() { return advantages; }
    public void setAdvantages(String advantages) { this.advantages = advantages; }

    public String getRelatedComponents() { return relatedComponents; }
    public void setRelatedComponents(String relatedComponents) { this.relatedComponents = relatedComponents; }

    public String getAccentColorHex() { return accentColorHex; }
    public void setAccentColorHex(String accentColorHex) { this.accentColorHex = accentColorHex; }

    public Color getAccentColor() {
        try {
            return Color.decode(accentColorHex);
        } catch (Exception e) {
            return new Color(0, 229, 255);
        }
    }

    public String getModelFile() { return modelFile; }
    public void setModelFile(String modelFile) { this.modelFile = modelFile; }

    public float getExplodeX() { return explodeX; }
    public void setExplodeX(float explodeX) { this.explodeX = explodeX; }

    public float getExplodeY() { return explodeY; }
    public void setExplodeY(float explodeY) { this.explodeY = explodeY; }

    public float getExplodeZ() { return explodeZ; }
    public void setExplodeZ(float explodeZ) { this.explodeZ = explodeZ; }

    public int getAssemblyStep() { return assemblyStep; }
    public void setAssemblyStep(int assemblyStep) { this.assemblyStep = assemblyStep; }

    @Override
    public String toString() {
        return name;
    }
}
