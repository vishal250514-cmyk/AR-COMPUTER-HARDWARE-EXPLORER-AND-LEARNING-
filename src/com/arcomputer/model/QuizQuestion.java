package com.arcomputer.model;

/**
 * Educational quiz question supporting 5 interactive quiz formats.
 */
public class QuizQuestion {
    public enum QuestionType {
        IDENTIFY("Identify Hardware (3D)"),
        MATCH("Match Function"),
        FIND_ON_BOARD("Find on 3D Motherboard"),
        MCQ("Multiple Choice"),
        ASSEMBLY_CHALLENGE("Assembly Challenge");

        private final String displayName;

        QuestionType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public enum Difficulty {
        BEGINNER("Beginner", 30),
        INTERMEDIATE("Intermediate", 22),
        EXPERT("Expert", 15);

        private final String label;
        private final int secondsPerQuestion;

        Difficulty(String label, int secondsPerQuestion) {
            this.label = label;
            this.secondsPerQuestion = secondsPerQuestion;
        }

        public String getLabel() { return label; }
        public int getSecondsPerQuestion() { return secondsPerQuestion; }
    }

    private int id;
    private QuestionType type;
    private Difficulty difficulty;
    private String targetComponentKey;
    private String questionText;
    private String[] options;
    private int correctIndex;
    private String explanation;

    public QuizQuestion() {
    }

    public QuizQuestion(int id, QuestionType type, Difficulty difficulty, String targetComponentKey,
                        String questionText, String[] options, int correctIndex, String explanation) {
        this.id = id;
        this.type = type;
        this.difficulty = difficulty;
        this.targetComponentKey = targetComponentKey;
        this.questionText = questionText;
        this.options = options;
        this.correctIndex = correctIndex;
        this.explanation = explanation;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public QuestionType getType() { return type; }
    public void setType(QuestionType type) { this.type = type; }

    public Difficulty getDifficulty() { return difficulty; }
    public void setDifficulty(Difficulty difficulty) { this.difficulty = difficulty; }

    public String getTargetComponentKey() { return targetComponentKey; }
    public void setTargetComponentKey(String targetComponentKey) { this.targetComponentKey = targetComponentKey; }

    public String getQuestionText() { return questionText; }
    public void setQuestionText(String questionText) { this.questionText = questionText; }

    public String[] getOptions() { return options; }
    public void setOptions(String[] options) { this.options = options; }

    public int getCorrectIndex() { return correctIndex; }
    public void setCorrectIndex(int correctIndex) { this.correctIndex = correctIndex; }

    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }
}
