package onlinexamsystemjavaproject;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class OnlineExamSystem {

    // ---- Teacher settings: change these to customize the exam ----
    static final int MARKS_PER_QUESTION = 2;
    static final double NEGATIVE_MARK = 0.5;   // deducted for each wrong answer
    static final int DURATION_MINUTES = 120;   // 2 hours

    public static void main(String[] args) {
        SwingUtilities.invokeLater(ExamFrame::new);
    }
}

// ================= Abstraction + Inheritance =================
abstract class User {
    private String name;

    User(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    abstract String getRole();
}

class Student extends User {
    private String rollNo;

    Student(String name, String rollNo) {
        super(name);
        this.rollNo = rollNo;
    }

    public String getRollNo() {
        return rollNo;
    }

    @Override
    String getRole() {
        return "Student";
    }
}

// ================= Question model =================
enum QuestionStatus { NOT_VISITED, NOT_ANSWERED, ANSWERED, MARKED_FOR_REVIEW }

class Question {
    private String text;
    private String section;
    private String optionA, optionB, optionC, optionD;
    private char correctAnswer;

    Question(String text, String section, String optionA, String optionB,
              String optionC, String optionD, char correctAnswer) {
        this.text = text;
        this.section = section;
        this.optionA = optionA;
        this.optionB = optionB;
        this.optionC = optionC;
        this.optionD = optionD;
        this.correctAnswer = correctAnswer;
    }

    public String getQuestionText() { return text; }
    public String getSection() { return section; }
    public char getCorrectAnswer() { return correctAnswer; }

    public String getOptionText(char option) {
        switch (option) {
            case 'A': return optionA;
            case 'B': return optionB;
            case 'C': return optionC;
            case 'D': return optionD;
            default: return "";
        }
    }

    public boolean isCorrect(char given) {
        return given == correctAnswer;
    }
}

// ================= Main window / controller =================
class ExamFrame extends JFrame {

    private List<Question> questions = new ArrayList<>();
    private char[] selectedAnswers;
    private boolean[] marked;
    private boolean[] visited;
    private int currentIndex = 0;

    private Student student;
    private int remainingSeconds;
    private Timer countdownTimer; // javax.swing.Timer

    private CardLayout cardLayout = new CardLayout();
    private JPanel cardsPanel = new JPanel(cardLayout);

    private LoginPanel loginPanel;
    private InstructionsPanel instructionsPanel;
    private ExamPanel examPanel;
    private ResultPanel resultPanel;

    ExamFrame() {
        super("Online Examination System");
        loadQuestions();

        selectedAnswers = new char[questions.size()];
        marked = new boolean[questions.size()];
        visited = new boolean[questions.size()];

        loginPanel = new LoginPanel(this);
        instructionsPanel = new InstructionsPanel(this);
        examPanel = new ExamPanel(this);
        resultPanel = new ResultPanel();

        cardsPanel.add(loginPanel, "login");
        cardsPanel.add(instructionsPanel, "instructions");
        cardsPanel.add(examPanel, "exam");
        cardsPanel.add(resultPanel, "result");

        add(cardsPanel);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(950, 650);
        setLocationRelativeTo(null);
        setResizable(false);
        setVisible(true);
    }

    private void loadQuestions() {
        questions.add(new Question(
                "Which language is used for OOP?", "Programming Basics",
                "HTML", "Java", "CSS", "SQL", 'B'));
        questions.add(new Question(
                "Which keyword is used for inheritance in Java?", "OOP Concepts",
                "this", "super", "extends", "static", 'C'));
        questions.add(new Question(
                "Which concept hides internal implementation?", "OOP Concepts",
                "Inheritance", "Encapsulation", "Polymorphism", "Looping", 'B'));
        questions.add(new Question(
                "Which method is the starting point of a Java program?", "Programming Basics",
                "start()", "run()", "main()", "execute()", 'C'));
        questions.add(new Question(
                "Which keyword creates an object in Java?", "OOP Concepts",
                "class", "new", "object", "create", 'B'));
    }

    List<Question> getQuestions() { return questions; }
    char[] getSelectedAnswers() { return selectedAnswers; }
    boolean[] getMarked() { return marked; }
    boolean[] getVisited() { return visited; }
    int getCurrentIndex() { return currentIndex; }
    void setCurrentIndex(int i) { currentIndex = i; }

    // ---- called by LoginPanel ----
    void onLoginSuccess(String name, String rollNo) {
        student = new Student(name, rollNo);
        instructionsPanel.refresh(student, questions, OnlineExamSystem.DURATION_MINUTES,
                OnlineExamSystem.MARKS_PER_QUESTION, OnlineExamSystem.NEGATIVE_MARK);
        cardLayout.show(cardsPanel, "instructions");
    }

    // ---- called by InstructionsPanel ----
    void onStartExam() {
        remainingSeconds = OnlineExamSystem.DURATION_MINUTES * 60;
        currentIndex = 0;
        examPanel.prepareForStart(student);
        examPanel.loadQuestion(0);
        cardLayout.show(cardsPanel, "exam");

        countdownTimer = new Timer(1000, e -> tick());
        countdownTimer.start();
    }

    private void tick() {
        remainingSeconds--;
        examPanel.updateTimerLabel(remainingSeconds);
        if (remainingSeconds <= 0) {
            countdownTimer.stop();
            examPanel.saveCurrentAnswer();
            JOptionPane.showMessageDialog(this,
                    "Time is up! Your exam will be submitted automatically.",
                    "Time's Up", JOptionPane.WARNING_MESSAGE);
            finalizeAndShowResult();
        }
    }

    // called by ExamPanel on confirmed Submit, or by tick() on timeout
    void finalizeAndShowResult() {
        if (countdownTimer != null) countdownTimer.stop();

        int correct = 0, wrong = 0, unanswered = 0;
        for (int i = 0; i < questions.size(); i++) {
            char ans = selectedAnswers[i];
            if (ans == 0) unanswered++;
            else if (questions.get(i).isCorrect(ans)) correct++;
            else wrong++;
        }

        double marksObtained = correct * OnlineExamSystem.MARKS_PER_QUESTION
                - wrong * OnlineExamSystem.NEGATIVE_MARK;
        double maxMarks = questions.size() * OnlineExamSystem.MARKS_PER_QUESTION;
        double percentage = (marksObtained / maxMarks) * 100.0;

        resultPanel.showResult(student, questions, selectedAnswers,
                correct, wrong, unanswered, marksObtained, maxMarks, percentage);
        cardLayout.show(cardsPanel, "result");
    }
}

// ================= Screen 1: Login =================
class LoginPanel extends JPanel {
    private ExamFrame frame;
    private JTextField nameField = new JTextField(20);
    private JTextField rollField = new JTextField(20);

    LoginPanel(ExamFrame frame) {
        this.frame = frame;
        setLayout(new GridBagLayout());
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(10, 10, 10, 10);

        JLabel title = new JLabel("ONLINE EXAMINATION SYSTEM");
        title.setFont(new Font("SansSerif", Font.BOLD, 24));
        gc.gridx = 0; gc.gridy = 0; gc.gridwidth = 2;
        add(title, gc);

        gc.gridwidth = 1;
        gc.gridy = 1; gc.gridx = 0;
        add(new JLabel("Enter Your Name:"), gc);
        gc.gridx = 1;
        add(nameField, gc);

        gc.gridy = 2; gc.gridx = 0;
        add(new JLabel("Enter Roll No (10 chars):"), gc);
        gc.gridx = 1;
        add(rollField, gc);

        JButton continueBtn = new JButton("Continue");
        continueBtn.addActionListener(e -> handleContinue());
        gc.gridy = 3; gc.gridx = 0; gc.gridwidth = 2;
        add(continueBtn, gc);
    }

    private void handleContinue() {
        String name = nameField.getText().trim();
        String roll = rollField.getText().trim();

        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter your name.",
                    "Missing Name", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (!isValidRollNumber(roll)) {
            JOptionPane.showMessageDialog(this,
                    "Roll number must be exactly 10 characters,\n" +
                    "a combination of letters and numbers.\nEnter your full roll number.",
                    "Invalid Roll Number", JOptionPane.ERROR_MESSAGE);
            return;
        }
        frame.onLoginSuccess(name, roll);
    }

    private boolean isValidRollNumber(String roll) {
        if (roll.length() != 10) return false;
        boolean hasLetter = false, hasDigit = false;
        for (char c : roll.toCharArray()) {
            if (Character.isLetter(c)) hasLetter = true;
            else if (Character.isDigit(c)) hasDigit = true;
            else return false;
        }
        return hasLetter && hasDigit;
    }
}

// ================= Screen 2: Instructions =================
class InstructionsPanel extends JPanel {
    private JLabel headerLabel = new JLabel();
    private JTextArea infoArea = new JTextArea();

    InstructionsPanel(ExamFrame frame) {
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(20, 30, 20, 30));

        headerLabel.setFont(new Font("SansSerif", Font.BOLD, 20));
        add(headerLabel, BorderLayout.NORTH);

        infoArea.setEditable(false);
        infoArea.setLineWrap(true);
        infoArea.setWrapStyleWord(true);
        infoArea.setFont(new Font("SansSerif", Font.PLAIN, 14));
        add(new JScrollPane(infoArea), BorderLayout.CENTER);

        JButton startBtn = new JButton("Start Exam");
        startBtn.setFont(new Font("SansSerif", Font.BOLD, 16));
        startBtn.addActionListener(e -> frame.onStartExam());
        JPanel south = new JPanel();
        south.add(startBtn);
        add(south, BorderLayout.SOUTH);
    }

    void refresh(Student student, List<Question> questions, int durationMinutes,
                 int marksPerQuestion, double negativeMark) {
        headerLabel.setText("Welcome, " + student.getName()
                + "   (Roll No: " + student.getRollNo() + ")");

        Map<String, Integer> sectionCounts = new LinkedHashMap<>();
        for (Question q : questions) {
            sectionCounts.merge(q.getSection(), 1, Integer::sum);
        }

        StringBuilder sb = new StringBuilder();
        sb.append("EXAM INSTRUCTIONS\n");
        sb.append("=================\n\n");
        sb.append("Total Questions : ").append(questions.size()).append("\n");
        sb.append("Total Sections  : ").append(sectionCounts.size()).append("\n");
        for (Map.Entry<String, Integer> e : sectionCounts.entrySet()) {
            sb.append("   - ").append(e.getKey()).append(" (").append(e.getValue()).append(" questions)\n");
        }
        sb.append("Marks per Question : +").append(marksPerQuestion).append("\n");
        sb.append("Negative Marking   : -").append(negativeMark).append(" for each wrong answer\n");
        sb.append("Total Time         : ").append(durationMinutes).append(" minutes\n\n");
        sb.append("Please read carefully before you begin:\n");
        sb.append("1. Click 'Save & Next' to move to the next question. You may move on\n");
        sb.append("   whether or not you have selected an answer.\n");
        sb.append("2. Click 'Mark for Review & Next' to flag a question and come back to it later.\n");
        sb.append("3. Click 'Clear Response' to remove your selected answer for the current question.\n");
        sb.append("4. The question palette on the right shows your progress:\n");
        sb.append("     Green = Answered, Red = Not Answered,\n");
        sb.append("     Purple = Marked for Review, Gray = Not Visited.\n");
        sb.append("5. Click any question number in the palette to jump to it directly.\n");
        sb.append("6. Click 'Submit' when you are ready to finish. You will see how many\n");
        sb.append("   questions are answered / not answered before final submission.\n");
        sb.append("7. The exam will auto-submit when the time runs out.\n");

        infoArea.setText(sb.toString());
        infoArea.setCaretPosition(0);
    }
}

// ================= Screen 3: Exam =================
class ExamPanel extends JPanel {
    private ExamFrame frame;

    private JLabel studentLabel = new JLabel();
    private JLabel timerLabel = new JLabel();
    private JLabel questionHeaderLabel = new JLabel();
    private JTextArea questionTextArea = new JTextArea();
    private JRadioButton[] optionButtons = new JRadioButton[4];
    private ButtonGroup optionGroup = new ButtonGroup();

    private JPanel paletteGrid = new JPanel();
    private JButton[] paletteButtons;

    private JLabel answeredCountLabel = new JLabel();
    private JLabel notAnsweredCountLabel = new JLabel();
    private JLabel markedCountLabel = new JLabel();
    private JLabel notVisitedCountLabel = new JLabel();

    private JButton prevBtn = new JButton("Previous");
    private JButton clearBtn = new JButton("Clear Response");
    private JButton markNextBtn = new JButton("Mark for Review & Next");
    private JButton saveNextBtn = new JButton("Save & Next");
    private JButton submitBtn = new JButton("Submit");

    ExamPanel(ExamFrame frame) {
        this.frame = frame;
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        // ---- Header ----
        JPanel header = new JPanel(new BorderLayout());
        studentLabel.setFont(new Font("SansSerif", Font.PLAIN, 14));
        timerLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        timerLabel.setForeground(new Color(180, 0, 0));
        header.add(studentLabel, BorderLayout.WEST);
        header.add(timerLabel, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // ---- Center: question (left) + palette (right) ----
        JPanel center = new JPanel(new BorderLayout(10, 10));

        JPanel questionPanel = new JPanel();
        questionPanel.setLayout(new BoxLayout(questionPanel, BoxLayout.Y_AXIS));
        questionPanel.setBorder(BorderFactory.createTitledBorder("Question"));

        questionHeaderLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        questionHeaderLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        questionPanel.add(questionHeaderLabel);
        questionPanel.add(Box.createVerticalStrut(8));

        questionTextArea.setEditable(false);
        questionTextArea.setLineWrap(true);
        questionTextArea.setWrapStyleWord(true);
        questionTextArea.setFont(new Font("SansSerif", Font.PLAIN, 16));
        questionTextArea.setAlignmentX(Component.LEFT_ALIGNMENT);
        questionTextArea.setMaximumSize(new Dimension(500, 80));
        questionPanel.add(questionTextArea);
        questionPanel.add(Box.createVerticalStrut(15));

        String[] optionLabels = {"A", "B", "C", "D"};
        for (int i = 0; i < 4; i++) {
            optionButtons[i] = new JRadioButton();
            optionButtons[i].setFont(new Font("SansSerif", Font.PLAIN, 15));
            optionButtons[i].setAlignmentX(Component.LEFT_ALIGNMENT);
            optionGroup.add(optionButtons[i]);
            questionPanel.add(optionButtons[i]);
            questionPanel.add(Box.createVerticalStrut(6));
        }

        center.add(questionPanel, BorderLayout.CENTER);

        // ---- Right: palette ----
        JPanel rightPanel = new JPanel(new BorderLayout(5, 5));
        rightPanel.setPreferredSize(new Dimension(230, 0));
        rightPanel.setBorder(BorderFactory.createTitledBorder("Question Palette"));

        paletteGrid.setLayout(new GridLayout(0, 5, 4, 4));
        rightPanel.add(new JScrollPane(paletteGrid), BorderLayout.CENTER);

        JPanel summary = new JPanel(new GridLayout(4, 1));
        answeredCountLabel.setForeground(new Color(0, 130, 0));
        notAnsweredCountLabel.setForeground(new Color(180, 0, 0));
        markedCountLabel.setForeground(new Color(130, 0, 160));
        notVisitedCountLabel.setForeground(Color.GRAY);
        summary.add(answeredCountLabel);
        summary.add(notAnsweredCountLabel);
        summary.add(markedCountLabel);
        summary.add(notVisitedCountLabel);
        rightPanel.add(summary, BorderLayout.SOUTH);

        center.add(rightPanel, BorderLayout.EAST);
        add(center, BorderLayout.CENTER);

        // ---- Bottom navigation ----
        JPanel nav = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        prevBtn.addActionListener(e -> onPrevious());
        clearBtn.addActionListener(e -> onClear());
        markNextBtn.addActionListener(e -> onMarkForReviewAndNext());
        saveNextBtn.addActionListener(e -> onSaveAndNext());
        submitBtn.addActionListener(e -> onSubmit());
        submitBtn.setBackground(new Color(0, 130, 0));
        submitBtn.setForeground(Color.WHITE);

        nav.add(prevBtn);
        nav.add(clearBtn);
        nav.add(markNextBtn);
        nav.add(saveNextBtn);
        nav.add(submitBtn);
        add(nav, BorderLayout.SOUTH);
    }

    void prepareForStart(Student student) {
        studentLabel.setText("Candidate: " + student.getName() + "   |   Roll No: " + student.getRollNo());

        int n = frame.getQuestions().size();
        paletteButtons = new JButton[n];
        paletteGrid.removeAll();
        for (int i = 0; i < n; i++) {
            final int idx = i;
            JButton b = new JButton(String.valueOf(i + 1));
            b.setMargin(new Insets(2, 2, 2, 2));
            b.addActionListener(e -> jumpToQuestion(idx));
            paletteButtons[i] = b;
            paletteGrid.add(b);
        }
        paletteGrid.revalidate();
        paletteGrid.repaint();
        updatePalette();
    }

    void loadQuestion(int index) {
        frame.setCurrentIndex(index);
        frame.getVisited()[index] = true;

        Question q = frame.getQuestions().get(index);
        questionHeaderLabel.setText("Question " + (index + 1) + " of " + frame.getQuestions().size()
                + "   [" + q.getSection() + "]");
        questionTextArea.setText(q.getQuestionText());

        String[] labels = {"A", "B", "C", "D"};
        for (int i = 0; i < 4; i++) {
            char letter = labels[i].charAt(0);
            optionButtons[i].setText(labels[i] + ". " + q.getOptionText(letter));
        }

        optionGroup.clearSelection();
        char ans = frame.getSelectedAnswers()[index];
        if (ans == 'A') optionButtons[0].setSelected(true);
        else if (ans == 'B') optionButtons[1].setSelected(true);
        else if (ans == 'C') optionButtons[2].setSelected(true);
        else if (ans == 'D') optionButtons[3].setSelected(true);

        prevBtn.setEnabled(index > 0);
        boolean isLast = (index == frame.getQuestions().size() - 1);
        saveNextBtn.setEnabled(!isLast);
        markNextBtn.setEnabled(!isLast);

        updatePalette();
    }

    void saveCurrentAnswer() {
        int index = frame.getCurrentIndex();
        char sel = 0;
        if (optionButtons[0].isSelected()) sel = 'A';
        else if (optionButtons[1].isSelected()) sel = 'B';
        else if (optionButtons[2].isSelected()) sel = 'C';
        else if (optionButtons[3].isSelected()) sel = 'D';
        frame.getSelectedAnswers()[index] = sel;
    }

    private void onPrevious() {
        saveCurrentAnswer();
        int index = frame.getCurrentIndex();
        if (index > 0) loadQuestion(index - 1);
    }

    private void onClear() {
        optionGroup.clearSelection();
        frame.getSelectedAnswers()[frame.getCurrentIndex()] = 0;
        updatePalette();
    }

    private void onMarkForReviewAndNext() {
        saveCurrentAnswer();
        frame.getMarked()[frame.getCurrentIndex()] = true;
        int index = frame.getCurrentIndex();
        if (index < frame.getQuestions().size() - 1) loadQuestion(index + 1);
        else updatePalette();
    }

    private void onSaveAndNext() {
        saveCurrentAnswer();
        frame.getMarked()[frame.getCurrentIndex()] = false;
        int index = frame.getCurrentIndex();
        if (index < frame.getQuestions().size() - 1) loadQuestion(index + 1);
        else updatePalette();
    }

    private void jumpToQuestion(int index) {
        saveCurrentAnswer();
        loadQuestion(index);
    }

    private void onSubmit() {
        saveCurrentAnswer();

        int answered = 0, notAnswered = 0, markedCount = 0, notVisited = 0;
        char[] answers = frame.getSelectedAnswers();
        boolean[] marked = frame.getMarked();
        boolean[] visited = frame.getVisited();

        for (int i = 0; i < answers.length; i++) {
            if (marked[i]) markedCount++;
            if (!visited[i]) notVisited++;
            else if (answers[i] != 0) answered++;
            else notAnswered++;
        }

        String message = String.format(
                "Answered         : %d%nNot Answered     : %d%nMarked for Review: %d%nNot Visited      : %d%n%nAre you sure you want to submit the exam?",
                answered, notAnswered, markedCount, notVisited);

        int choice = JOptionPane.showConfirmDialog(this, message, "Submit Exam",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);

        if (choice == JOptionPane.YES_OPTION) {
            frame.finalizeAndShowResult();
        }
    }

    void updateTimerLabel(int remainingSeconds) {
        int h = remainingSeconds / 3600;
        int m = (remainingSeconds % 3600) / 60;
        int s = remainingSeconds % 60;
        timerLabel.setText(String.format("Time Left: %02d:%02d:%02d", h, m, s));
        if (remainingSeconds <= 300) {
            timerLabel.setForeground(Color.RED);
        }
    }

    void updatePalette() {
        char[] answers = frame.getSelectedAnswers();
        boolean[] marked = frame.getMarked();
        boolean[] visited = frame.getVisited();

        int answeredCount = 0, notAnsweredCount = 0, markedCount = 0, notVisitedCount = 0;

        for (int i = 0; i < paletteButtons.length; i++) {
            Color color;
            if (marked[i]) {
                color = new Color(170, 80, 200);
                markedCount++;
            } else if (answers[i] != 0) {
                color = new Color(60, 170, 60);
                answeredCount++;
            } else if (visited[i]) {
                color = new Color(220, 70, 70);
                notAnsweredCount++;
            } else {
                color = Color.LIGHT_GRAY;
                notVisitedCount++;
            }
            paletteButtons[i].setBackground(color);
            paletteButtons[i].setOpaque(true);
            paletteButtons[i].setBorderPainted(i == frame.getCurrentIndex());
        }

        answeredCountLabel.setText("Answered: " + answeredCount);
        notAnsweredCountLabel.setText("Not Answered: " + notAnsweredCount);
        markedCountLabel.setText("Marked for Review: " + markedCount);
        notVisitedCountLabel.setText("Not Visited: " + notVisitedCount);
    }
}

// ================= Screen 4: Result =================
class ResultPanel extends JPanel {
    private JLabel summaryLabel = new JLabel();
    private JTextArea reviewArea = new JTextArea();

    ResultPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(20, 30, 20, 30));

        summaryLabel.setFont(new Font("SansSerif", Font.PLAIN, 15));
        add(summaryLabel, BorderLayout.NORTH);

        reviewArea.setEditable(false);
        reviewArea.setLineWrap(true);
        reviewArea.setWrapStyleWord(true);
        reviewArea.setFont(new Font("Monospaced", Font.PLAIN, 13));
        add(new JScrollPane(reviewArea), BorderLayout.CENTER);

        JButton closeBtn = new JButton("Close");
        closeBtn.addActionListener(e -> System.exit(0));
        JPanel south = new JPanel();
        south.add(closeBtn);
        add(south, BorderLayout.SOUTH);
    }

    void showResult(Student student, List<Question> questions, char[] answers,
                     int correct, int wrong, int unanswered,
                     double marksObtained, double maxMarks, double percentage) {

        String status = percentage >= 40 ? "PASS" : "FAIL";

        StringBuilder sb = new StringBuilder("<html><body style='width: 500px;'>");
        sb.append("<h2>RESULT</h2>");
        sb.append("Name: ").append(student.getName()).append("<br>");
        sb.append("Roll No: ").append(student.getRollNo()).append("<br><br>");
        sb.append("Total Questions: ").append(questions.size()).append("<br>");
        sb.append("Correct: ").append(correct)
          .append(" &nbsp;&nbsp; Wrong: ").append(wrong)
          .append(" &nbsp;&nbsp; Not Answered: ").append(unanswered).append("<br>");
        sb.append(String.format("Marks Obtained: %.2f / %.2f<br>", marksObtained, maxMarks));
        sb.append(String.format("Percentage: %.2f%%<br>", percentage));
        sb.append("Status: <b>").append(status).append("</b>");
        sb.append("</body></html>");

        summaryLabel.setText(sb.toString());

        StringBuilder review = new StringBuilder();
        boolean anyIssue = false;
        int qNum = 1;
        for (Question q : questions) {
            char given = answers[qNum - 1];
            boolean isWrongOrSkipped = (given == 0) || !q.isCorrect(given);
            if (isWrongOrSkipped) {
                anyIssue = true;
                review.append("Q").append(qNum).append(". ").append(q.getQuestionText()).append("\n");
                String givenText = (given == 0) ? "Not Answered"
                        : given + " (" + q.getOptionText(given) + ")";
                review.append("   Your Answer    : ").append(givenText).append("\n");
                review.append("   Correct Answer : ").append(q.getCorrectAnswer())
                      .append(" (").append(q.getOptionText(q.getCorrectAnswer())).append(")\n\n");
            }
            qNum++;
        }

        if (!anyIssue) {
            review.append("Great job! All your answers were correct.");
        }

        reviewArea.setText(review.toString());
        reviewArea.setCaretPosition(0);
    }
}
