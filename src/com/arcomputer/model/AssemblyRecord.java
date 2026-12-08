package com.arcomputer.model;

/**
 * Saved virtual PC assembly completion record.
 */
public class AssemblyRecord {
    private int id;
    private String studentName;
    private int stepsCompleted;
    private int mistakes;
    private int durationSeconds;
    private String completedAt;

    public AssemblyRecord(int id, String studentName, int stepsCompleted, int mistakes,
                          int durationSeconds, String completedAt) {
        this.id = id;
        this.studentName = studentName;
        this.stepsCompleted = stepsCompleted;
        this.mistakes = mistakes;
        this.durationSeconds = durationSeconds;
        this.completedAt = completedAt;
    }

    public int getId() { return id; }
    public String getStudentName() { return studentName; }
    public int getStepsCompleted() { return stepsCompleted; }
    public int getMistakes() { return mistakes; }
    public int getDurationSeconds() { return durationSeconds; }
    public String getCompletedAt() { return completedAt; }
}
