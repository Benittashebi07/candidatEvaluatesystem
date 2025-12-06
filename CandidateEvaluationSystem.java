import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.nio.file.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;

/**
 * CandidateEvaluationSystem.java
 *
 * Single-file Java Swing application.
 * - File storage for users, questions, results.
 * - Admin can view results & edit questions.
 * - Candidates can register, login, take randomized tests.
 *
 * Files created/used:
 *  - users.txt       (email|name|password)
 *  - questions.txt   (id|question|A|B|C|D|correct)
 *  - results.txt     (timestamp|email|name|score|total|PASS/FAIL)
 *
 * Default admin credentials: admin / 1234
 *
 * Author: Generated for user
 */
public class CandidateEvaluationSystem extends JFrame {

    // File names
    private static final String USERS_FILE = "users.txt";
    private static final String QUESTIONS_FILE = "questions.txt";
    private static final String RESULTS_FILE = "results.txt";

    // Admin credentials (change here if you want)
    private static final String ADMIN_USER = "admin";
    private static final String ADMIN_PASS = "1234";

    // Test settings
    private static final int QUESTIONS_PER_TEST = 5;
    private static final double PASS_THRESHOLD = 0.5; // 50%

    // Main UI
    private CardLayout cardLayout;
    private JPanel mainPanel;

    // Shared components
    // Registration fields
    private JTextField regNameField, regEmailField;
    private JPasswordField regPassField;

    // Candidate login
    private JTextField candLoginEmailField;
    private JPasswordField candLoginPassField;

    // Admin login
    private JTextField adminUserField;
    private JPasswordField adminPassField;

    // Candidate test dynamic components
    private List<Question> currentQuestions;
    private Map<Integer, ButtonGroup> answerGroups; // maps question index -> ButtonGroup
    private String loggedInEmail;
    private String loggedInName;

    // Admin tables
    private DefaultTableModel questionTableModel;
    private DefaultTableModel resultsTableModel;

    // Result panel labels
    private JLabel lastScoreLabel;
    private JLabel lastResultLabel;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            CandidateEvaluationSystem app = new CandidateEvaluationSystem();
            app.setVisible(true);
        });
    }

    public CandidateEvaluationSystem() {
        setTitle("Candidate Evaluation System");
        setSize(900, 600);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        ensureFilesExistAndSeed();

        cardLayout = new CardLayout();
        mainPanel = new JPanel(cardLayout);

        // add panels
        mainPanel.add(homePanel(), "Home");
        mainPanel.add(registerPanel(), "Register");
        mainPanel.add(candidateLoginPanel(), "CandidateLogin");
        mainPanel.add(candidateDashboardPanel(), "CandidateDash");
        mainPanel.add(adminLoginPanel(), "AdminLogin");
        mainPanel.add(adminDashboardPanel(), "AdminDash");
        mainPanel.add(testPanelWrapper(), "Test");
        mainPanel.add(resultPanel(), "Result");
        // <-- NEW: candidate-only results viewer (separate from admin)
        mainPanel.add(candidateResultViewerPanel(), "CandidateResults");

        add(mainPanel);
        cardLayout.show(mainPanel, "Home");
    }

    // ---------- File setup ----------
    private void ensureFilesExistAndSeed() {
        try {
            if (!Files.exists(Paths.get(USERS_FILE))) {
                Files.createFile(Paths.get(USERS_FILE));
            }
            if (!Files.exists(Paths.get(QUESTIONS_FILE))) {
                Files.createFile(Paths.get(QUESTIONS_FILE));
                // seed some default questions
                List<String> seed = Arrays.asList(
                    "1|What is Java?|A programming language|A beverage|An OS|A markup language|A",
                    "2|Which keyword is used for inheritance in Java?|use|inherits|extends|implements|C",
                    "3|Which method starts a thread?|run()|execute()|start()|init()|C",
                    "4|What is OOP?|Object Oriented Programming|Open Office Project|Optional Operation Process|None|A",
                    "5|Which is NOT a Java feature?|Object-oriented|Low-level|Secure|Platform independent|B",
                    "6|Which collection allows duplicate elements?|Set|List|Map|Tree|B"
                );
                Files.write(Paths.get(QUESTIONS_FILE), seed);
            }
            if (!Files.exists(Paths.get(RESULTS_FILE))) {
                Files.createFile(Paths.get(RESULTS_FILE));
            }
        } catch (IOException e) {
            showError("Error initializing storage files: " + e.getMessage());
        }
    }

    // ---------- Panels: Home ----------
    private JPanel homePanel() {
        JPanel p = new JPanel(new BorderLayout());
        JPanel center = new JPanel(new GridLayout(5, 1, 10, 10));
        center.setBorder(BorderFactory.createEmptyBorder(40, 200, 40, 200));

        JLabel title = new JLabel("Candidate Evaluation System", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 24));
        p.add(title, BorderLayout.NORTH);

        JButton registerBtn = new JButton("Register (New Candidate)");
        JButton loginBtn = new JButton("Login (Existing Candidate)");
        JButton adminBtn = new JButton("Admin Login");
        JButton exitBtn = new JButton("Exit");

        center.add(registerBtn);
        center.add(loginBtn);
        center.add(adminBtn);
        center.add(new JLabel("")); // spacer
        center.add(exitBtn);

        p.add(center, BorderLayout.CENTER);

        registerBtn.addActionListener(e -> cardLayout.show(mainPanel, "Register"));
        loginBtn.addActionListener(e -> cardLayout.show(mainPanel, "CandidateLogin"));
        adminBtn.addActionListener(e -> cardLayout.show(mainPanel, "AdminLogin"));
        exitBtn.addActionListener(e -> System.exit(0));

        return p;
    }

    // ---------- Panels: Register ----------
    private JPanel registerPanel() {
        JPanel p = new JPanel(new GridLayout(6, 2, 10, 10));
        p.setBorder(BorderFactory.createEmptyBorder(40, 200, 40, 200));

        p.add(new JLabel("Full Name:"));
        regNameField = new JTextField();
        p.add(regNameField);

        p.add(new JLabel("Email:"));
        regEmailField = new JTextField();
        p.add(regEmailField);

        p.add(new JLabel("Password:"));
        regPassField = new JPasswordField();
        p.add(regPassField);

        JButton doRegister = new JButton("Register");
        JButton back = new JButton("Back to Home");

        p.add(doRegister);
        p.add(back);

        doRegister.addActionListener(e -> doRegister());
        back.addActionListener(e -> {
            clearRegisterFields();
            cardLayout.show(mainPanel, "Home");
        });

        return p;
    }

    private void clearRegisterFields() {
        regNameField.setText("");
        regEmailField.setText("");
        regPassField.setText("");
    }

    private void doRegister() {
        String name = regNameField.getText().trim();
        String email = regEmailField.getText().trim();
        String pass = new String(regPassField.getPassword()).trim();

        if (name.isEmpty() || email.isEmpty() || pass.isEmpty()) {
            showError("Please fill all fields.");
            return;
        }
        // basic email uniqueness
        try {
            List<String> users = Files.readAllLines(Paths.get(USERS_FILE));
            for (String line : users) {
                if (line.trim().isEmpty()) continue;
                String[] parts = line.split("\\|");
                if (parts.length >= 1 && parts[0].equalsIgnoreCase(email)) {
                    showError("User already exists with that email.");
                    return;
                }
            }
            String record = email + "|" + name + "|" + pass;
            Files.write(Paths.get(USERS_FILE), Arrays.asList(record), StandardOpenOption.APPEND);
            JOptionPane.showMessageDialog(this, "Registration successful. You can now login.");
            clearRegisterFields();
            cardLayout.show(mainPanel, "Home");
        } catch (IOException ex) {
            showError("Error saving user: " + ex.getMessage());
        }
    }

    // ---------- Panels: Candidate Login ----------
    private JPanel candidateLoginPanel() {
        JPanel p = new JPanel(new GridLayout(5, 2, 10, 10));
        p.setBorder(BorderFactory.createEmptyBorder(40, 200, 40, 200));

        p.add(new JLabel("Email:"));
        candLoginEmailField = new JTextField();
        p.add(candLoginEmailField);

        p.add(new JLabel("Password:"));
        candLoginPassField = new JPasswordField();
        p.add(candLoginPassField);

        JButton login = new JButton("Login & Take Test");
        JButton back = new JButton("Back");

        p.add(login);
        p.add(back);

        login.addActionListener(e -> doCandidateLogin());
        back.addActionListener(e -> {
            candLoginEmailField.setText("");
            candLoginPassField.setText("");
            cardLayout.show(mainPanel, "Home");
        });

        return p;
    }

    private void doCandidateLogin() {
        String email = candLoginEmailField.getText().trim();
        String pass = new String(candLoginPassField.getPassword()).trim();

        if (email.isEmpty() || pass.isEmpty()) {
            showError("Fill email and password.");
            return;
        }

        try {
            List<String> users = Files.readAllLines(Paths.get(USERS_FILE));
            for (String line : users) {
                if (line.trim().isEmpty()) continue;
                String[] parts = line.split("\\|");
                if (parts.length < 3) continue;
                String uEmail = parts[0], uName = parts[1], uPass = parts[2];
                if (uEmail.equalsIgnoreCase(email) && uPass.equals(pass)) {
                    loggedInEmail = uEmail;
                    loggedInName = uName;
                    candLoginEmailField.setText("");
                    candLoginPassField.setText("");
                    prepareAndShowTest();
                    return;
                }
            }
            showError("Invalid email or password.");
        } catch (IOException ex) {
            showError("Error reading users file: " + ex.getMessage());
        }
    }

    // ---------- Panels: Admin Login ----------
    private JPanel adminLoginPanel() {
        JPanel p = new JPanel(new GridLayout(5, 2, 10, 10));
        p.setBorder(BorderFactory.createEmptyBorder(40, 250, 40, 250));

        p.add(new JLabel("Admin Username:"));
        adminUserField = new JTextField();
        p.add(adminUserField);

        p.add(new JLabel("Admin Password:"));
        adminPassField = new JPasswordField();
        p.add(adminPassField);

        JButton login = new JButton("Login");
        JButton back = new JButton("Back");

        p.add(login);
        p.add(back);

        login.addActionListener(e -> doAdminLogin());
        back.addActionListener(e -> cardLayout.show(mainPanel, "Home"));

        return p;
    }

    private void doAdminLogin() {
        String u = adminUserField.getText().trim();
        String p = new String(adminPassField.getPassword()).trim();

        if (u.equals(ADMIN_USER) && p.equals(ADMIN_PASS)) {
            adminUserField.setText("");
            adminPassField.setText("");
            loadQuestionsToTable();
            loadResultsToTable();
            cardLayout.show(mainPanel, "AdminDash");
        } else {
            showError("Invalid admin credentials.");
        }
    }

    // ---------- Panels: Candidate Dashboard (after login) ----------
    private JPanel candidateDashboardPanel() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JLabel lbl = new JLabel("Candidate Dashboard", SwingConstants.CENTER);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 18));
        p.add(lbl, BorderLayout.NORTH);

        JPanel center = new JPanel(new GridLayout(4, 1, 10, 10));
        center.setBorder(BorderFactory.createEmptyBorder(40, 200, 40, 200));
        JButton startTest = new JButton("Start Test (Random Questions)");
        JButton viewResults = new JButton("View My Results");
        JButton logout = new JButton("Logout");

        center.add(new JLabel()); // spacer
        center.add(startTest);
        center.add(viewResults);
        center.add(logout);

        p.add(center, BorderLayout.CENTER);

        startTest.addActionListener(e -> prepareAndShowTest());
        // <-- FIX: show candidate-only results viewer (no admin controls)
        viewResults.addActionListener(e -> {
            // refresh candidate results viewer before showing
            JPanel crv = candidateResultViewerPanel(); // builds a fresh table with loggedInEmail
            // replace existing entry in card so it shows latest results
            mainPanel.remove(mainPanel.getComponentZOrder(mainPanel.getComponent( findComponentIndexByName("CandidateResults") )));
            mainPanel.add(crv, "CandidateResults");
            cardLayout.show(mainPanel, "CandidateResults");
        });
        logout.addActionListener(e -> {
            loggedInEmail = null;
            loggedInName = null;
            cardLayout.show(mainPanel, "Home");
        });

        return p;
    }

    // utility to find component index by card name (used briefly above)
    private int findComponentIndexByName(String name) {
        Component[] comps = mainPanel.getComponents();
        for (int i = 0; i < comps.length; i++) {
            Component c = comps[i];
            if (c instanceof JPanel && name.equals(((JPanel) c).getName())) return i;
            // some panels may not have name set; attempt to check for "CandidateResults"
        }
        // fallback: return  -1 which will be handled
        return -1;
    }

    // ---------- Panels: Test ----------
    // We'll create test panel dynamically (a wrapper that will be filled before showing)
    private JPanel testPanelWrapper() {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setName("TestWrapper");
        return wrapper;
    }

    private void prepareAndShowTest() {
        // Load all questions from file
        List<Question> bank = loadQuestionsFromFile();
        if (bank.isEmpty()) {
            showError("No questions available. Contact admin.");
            return;
        }

        // Randomize and select QUESTIONS_PER_TEST (or fewer if not enough)
        Collections.shuffle(bank);
        int pick = Math.min(QUESTIONS_PER_TEST, bank.size());
        currentQuestions = new ArrayList<>(bank.subList(0, pick));

        // Build test UI
        JPanel testPanel = new JPanel();
        testPanel.setLayout(new BoxLayout(testPanel, BoxLayout.Y_AXIS));
        testPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("Test for: " + (loggedInName != null ? loggedInName : "Candidate"), SwingConstants.LEFT);
        title.setFont(new Font("SansSerif", Font.BOLD, 16));
        testPanel.add(title);
        testPanel.add(Box.createRigidArea(new Dimension(0, 10)));

        answerGroups = new HashMap<>();

        int qIndex = 0;
        for (Question q : currentQuestions) {
            JPanel qpanel = new JPanel();
            qpanel.setLayout(new BoxLayout(qpanel, BoxLayout.Y_AXIS));
            qpanel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Color.GRAY),
                    BorderFactory.createEmptyBorder(5,5,5,5)
            ));
            JLabel qlabel = new JLabel((qIndex+1) + ") " + q.questionText);
            qpanel.add(qlabel);

            JRadioButton a = new JRadioButton("A. " + q.optionA);
            JRadioButton b = new JRadioButton("B. " + q.optionB);
            JRadioButton c = new JRadioButton("C. " + q.optionC);
            JRadioButton d = new JRadioButton("D. " + q.optionD);

            ButtonGroup bg = new ButtonGroup();
            bg.add(a); bg.add(b); bg.add(c); bg.add(d);
            answerGroups.put(qIndex, bg);

            qpanel.add(a); qpanel.add(b); qpanel.add(c); qpanel.add(d);

            testPanel.add(qpanel);
            testPanel.add(Box.createRigidArea(new Dimension(0,10)));
            qIndex++;
        }

        JButton submit = new JButton("Submit Test");
        JButton cancel = new JButton("Cancel");
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.CENTER));
        btns.add(submit); btns.add(cancel);

        testPanel.add(btns);

        submit.addActionListener(e -> evaluateAndSaveResult());
        cancel.addActionListener(e -> {
            // return to candidate dashboard
            cardLayout.show(mainPanel, "CandidateDash");
        });

        JScrollPane scroll = new JScrollPane(testPanel);
        JPanel wrapper = (JPanel) getPanelByName("TestWrapper");
        wrapper.removeAll();
        wrapper.add(scroll, BorderLayout.CENTER);
        wrapper.revalidate();
        wrapper.repaint();

        cardLayout.show(mainPanel, "Test");
    }

    // ---------- Panels: Result (after a candidate finishes) ----------
    private JPanel resultPanel() {
        JPanel p = new JPanel(new GridLayout(5,1,10,10));
        p.setBorder(BorderFactory.createEmptyBorder(40, 200, 40, 200));
        JLabel title = new JLabel("Test Result", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 20));
        p.add(title);

        lastScoreLabel = new JLabel("", SwingConstants.CENTER);
        lastScoreLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        p.add(lastScoreLabel);

        lastResultLabel = new JLabel("", SwingConstants.CENTER);
        lastResultLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        p.add(lastResultLabel);

        JButton back = new JButton("Back to Home");
        JButton backDash = new JButton("Back to Dashboard");
        JPanel btns = new JPanel();
        btns.add(back);
        btns.add(backDash);
        p.add(btns);

        back.addActionListener(e -> {
            loggedInEmail = null;
            loggedInName = null;
            cardLayout.show(mainPanel, "Home");
        });

        backDash.addActionListener(e -> {
            cardLayout.show(mainPanel, "CandidateDash");
        });

        return p;
    }

    // Evaluate answers, save result to results file, and show result panel
    private void evaluateAndSaveResult() {
        if (currentQuestions == null || currentQuestions.isEmpty()) {
            showError("No test loaded.");
            return;
        }
        int correctCount = 0;
        int total = currentQuestions.size();

        for (int i = 0; i < total; i++) {
            Question q = currentQuestions.get(i);
            ButtonGroup bg = answerGroups.get(i);
            if (bg == null) continue;
            Enumeration<AbstractButton> elems = bg.getElements();
            String selected = "";
            while (elems.hasMoreElements()) {
                AbstractButton b = elems.nextElement();
                if (b.isSelected()) {
                    String text = b.getText();
                    if (text.length() > 0) selected = text.substring(0,1); // "A. ..." -> "A"
                    break;
                }
            }
            if (!selected.isEmpty() && selected.equalsIgnoreCase(q.correct)) {
                correctCount++;
            }
        }

        double percent = (double) correctCount / total;
        String passFail = (percent >= PASS_THRESHOLD) ? "PASS" : "FAIL";

        String timestamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
        String email = (loggedInEmail != null) ? loggedInEmail : "guest";
        String name = (loggedInName != null) ? loggedInName : "Guest";

        String record = timestamp + "|" + email + "|" + name + "|" + correctCount + "|" + total + "|" + passFail;
        try {
            Files.write(Paths.get(RESULTS_FILE), Arrays.asList(record), StandardOpenOption.APPEND);
        } catch (IOException e) {
            showError("Error saving result: " + e.getMessage());
        }

        lastScoreLabel.setText("Score: " + correctCount + " / " + total + " (" + String.format("%.0f", percent*100) + "%)");
        lastResultLabel.setText("Result: " + passFail);

        // show result panel
        cardLayout.show(mainPanel, "Result");
    }

    // ---------- Panels: Admin Dashboard ----------
    private JPanel adminDashboardPanel() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("Admin Dashboard", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 20));
        p.add(title, BorderLayout.NORTH);

        // center split: left question editor, right results viewer
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        split.setResizeWeight(0.45);

        // Left: Question editor
        JPanel left = new JPanel(new BorderLayout());
        left.setBorder(BorderFactory.createTitledBorder("Question Bank Editor"));

        questionTableModel = new DefaultTableModel(new Object[]{"ID","Question","A","B","C","D","Ans"}, 0) {
            public boolean isCellEditable(int row, int column) {
                return false; // edits via dialog
            }
        };
        JTable qTable = new JTable(questionTableModel);
        JScrollPane qScroll = new JScrollPane(qTable);
        left.add(qScroll, BorderLayout.CENTER);

        JPanel qBtns = new JPanel();
        JButton addQ = new JButton("Add Question");
        JButton delQ = new JButton("Delete Selected");
        JButton refreshQ = new JButton("Refresh");
        JButton saveQ = new JButton("Save to file");
        qBtns.add(addQ); qBtns.add(delQ); qBtns.add(refreshQ); qBtns.add(saveQ);
        left.add(qBtns, BorderLayout.SOUTH);

        // Right: Results viewer
        JPanel right = new JPanel(new BorderLayout());
        right.setBorder(BorderFactory.createTitledBorder("Results Viewer"));

        resultsTableModel = new DefaultTableModel(new Object[]{"Timestamp","Email","Name","Score","Total","Pass/Fail"}, 0) {
            public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable rTable = new JTable(resultsTableModel);
        JScrollPane rScroll = new JScrollPane(rTable);
        right.add(rScroll, BorderLayout.CENTER);

        JPanel rBtns = new JPanel();
        JButton loadAll = new JButton("Load All Results");
        JButton filterBy = new JButton("Filter by Email...");
        JButton viewReport = new JButton("View Selected Report");
        JButton back = new JButton("Logout Admin");
        rBtns.add(loadAll); rBtns.add(filterBy); rBtns.add(viewReport); rBtns.add(back);
        right.add(rBtns, BorderLayout.SOUTH);

        split.setLeftComponent(left);
        split.setRightComponent(right);

        p.add(split, BorderLayout.CENTER);

        // Button actions
        addQ.addActionListener(e -> addQuestionDialog());
        delQ.addActionListener(e -> {
            int sel = qTable.getSelectedRow();
            if (sel == -1) {
                showError("Select a question to delete.");
                return;
            }
            String id = (String) questionTableModel.getValueAt(sel, 0);
            if (JOptionPane.showConfirmDialog(this, "Delete question ID " + id + " ?") == JOptionPane.YES_OPTION) {
                questionTableModel.removeRow(sel);
            }
        });
        refreshQ.addActionListener(e -> loadQuestionsToTable());
        saveQ.addActionListener(e -> saveQuestionsFromTable());

        loadAll.addActionListener(e -> loadResultsToTable());
        filterBy.addActionListener(e -> {
            String email = JOptionPane.showInputDialog(this, "Enter candidate email to filter (empty to show all):");
            if (email != null) {
                if (email.trim().isEmpty()) loadResultsToTable();
                else filterResultsForCandidate(email.trim());
            }
        });
        viewReport.addActionListener(e -> {
            int sel = rTable.getSelectedRow();
            if (sel == -1) {
                showError("Select a result row.");
                return;
            }
            String timestamp = (String) resultsTableModel.getValueAt(sel, 0);
            String email = (String) resultsTableModel.getValueAt(sel, 1);
            String name = (String) resultsTableModel.getValueAt(sel, 2);
            String score = String.valueOf(resultsTableModel.getValueAt(sel, 3));
            String total = String.valueOf(resultsTableModel.getValueAt(sel, 4));
            String pass = (String) resultsTableModel.getValueAt(sel, 5);

            JOptionPane.showMessageDialog(this,
                    "Report\n\nTimestamp: " + timestamp +
                            "\nName: " + name +
                            "\nEmail: " + email +
                            "\nScore: " + score + " / " + total +
                            "\nResult: " + pass,
                    "Candidate Report",
                    JOptionPane.INFORMATION_MESSAGE);
        });
        back.addActionListener(e -> {
            cardLayout.show(mainPanel, "Home");
        });

        return p;
    }

    // ---------- Question CRUD ----------
    private List<Question> loadQuestionsFromFile() {
        List<Question> list = new ArrayList<>();
        try {
            List<String> lines = Files.readAllLines(Paths.get(QUESTIONS_FILE));
            for (String line : lines) {
                if (line.trim().isEmpty()) continue;
                String[] parts = line.split("\\|", -1);
                // expected: id|q|A|B|C|D|correct
                if (parts.length < 7) continue;
                Question q = new Question(parts[0], parts[1], parts[2], parts[3], parts[4], parts[5], parts[6]);
                list.add(q);
            }
        } catch (IOException e) {
            showError("Error reading questions: " + e.getMessage());
        }
        return list;
    }

    private void loadQuestionsToTable() {
        List<Question> list = loadQuestionsFromFile();
        if (questionTableModel == null) {
            questionTableModel = new DefaultTableModel(new Object[]{"ID","Question","A","B","C","D","Ans"}, 0);
        }
        questionTableModel.setRowCount(0);
        for (Question q : list) {
            questionTableModel.addRow(new Object[]{q.id, q.questionText, q.optionA, q.optionB, q.optionC, q.optionD, q.correct});
        }
    }

    private void saveQuestionsFromTable() {
        int rows = questionTableModel.getRowCount();
        List<String> out = new ArrayList<>();
        for (int i = 0; i < rows; i++) {
            String id = (String) questionTableModel.getValueAt(i, 0);
            String qtxt = (String) questionTableModel.getValueAt(i, 1);
            String a = (String) questionTableModel.getValueAt(i, 2);
            String b = (String) questionTableModel.getValueAt(i, 3);
            String c = (String) questionTableModel.getValueAt(i, 4);
            String d = (String) questionTableModel.getValueAt(i, 5);
            String ans = (String) questionTableModel.getValueAt(i, 6);
            out.add(id + "|" + qtxt + "|" + a + "|" + b + "|" + c + "|" + d + "|" + ans);
        }
        try {
            Files.write(Paths.get(QUESTIONS_FILE), out);
            JOptionPane.showMessageDialog(this, "Questions saved to " + QUESTIONS_FILE);
        } catch (IOException e) {
            showError("Error saving questions: " + e.getMessage());
        }
    }

    private void addQuestionDialog() {
        JTextField idField = new JTextField();
        JTextField qField = new JTextField();
        JTextField aField = new JTextField();
        JTextField bField = new JTextField();
        JTextField cField = new JTextField();
        JTextField dField = new JTextField();
        JComboBox<String> ansBox = new JComboBox<>(new String[]{"A","B","C","D"});

        JPanel panel = new JPanel(new GridLayout(14,1));
        panel.add(new JLabel("Question ID (unique):"));
        panel.add(idField);
        panel.add(new JLabel("Question Text:"));
        panel.add(qField);
        panel.add(new JLabel("Option A:"));
        panel.add(aField);
        panel.add(new JLabel("Option B:"));
        panel.add(bField);
        panel.add(new JLabel("Option C:"));
        panel.add(cField);
        panel.add(new JLabel("Option D:"));
        panel.add(dField);
        panel.add(new JLabel("Correct Option (A/B/C/D):"));
        panel.add(ansBox);

        int res = JOptionPane.showConfirmDialog(this, panel, "Add Question", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res == JOptionPane.OK_OPTION) {
            String id = idField.getText().trim();
            String qtxt = qField.getText().trim();
            String a = aField.getText().trim();
            String b = bField.getText().trim();
            String c = cField.getText().trim();
            String d = dField.getText().trim();
            String ans = (String) ansBox.getSelectedItem();

            if (id.isEmpty() || qtxt.isEmpty() || a.isEmpty() || b.isEmpty() || c.isEmpty() || d.isEmpty() || ans.isEmpty()) {
                showError("All fields are required.");
                return;
            }
            // add to table
            if (questionTableModel == null) loadQuestionsToTable();
            questionTableModel.addRow(new Object[]{id, qtxt, a, b, c, d, ans});
        }
    }

    // ---------- Results loading ----------
    private void loadResultsToTable() {
        if (resultsTableModel == null) resultsTableModel = new DefaultTableModel(new Object[]{"Timestamp","Email","Name","Score","Total","Pass/Fail"}, 0);
        resultsTableModel.setRowCount(0);
        try {
            List<String> lines = Files.readAllLines(Paths.get(RESULTS_FILE));
            for (String line : lines) {
                if (line.trim().isEmpty()) continue;
                String[] parts = line.split("\\|", -1); // timestamp|email|name|score|total|passfail
                if (parts.length < 6) continue;
                resultsTableModel.addRow(new Object[]{parts[0], parts[1], parts[2], parts[3], parts[4], parts[5]});
            }
        } catch (IOException e) {
            showError("Error reading results file: " + e.getMessage());
        }
    }

    private void filterResultsForCandidate(String email) {
        // reload, then filter
        loadResultsToTable();
        for (int i = resultsTableModel.getRowCount() - 1; i >= 0; i--) {
            String rowEmail = (String) resultsTableModel.getValueAt(i, 1);
            if (!rowEmail.equalsIgnoreCase(email)) resultsTableModel.removeRow(i);
        }
    }

    // ---------- Candidate-only Results Viewer (NEW) ----------
    private JPanel candidateResultViewerPanel() {
        JPanel p = new JPanel(new BorderLayout());
        p.setName("CandidateResults"); // important for replacement logic
        p.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("My Test Results", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        p.add(title, BorderLayout.NORTH);

        DefaultTableModel myResultModel = new DefaultTableModel(new Object[]{"Timestamp", "Score", "Total", "Result"}, 0) {
            public boolean isCellEditable(int row, int column) { return false; }
        };

        JTable table = new JTable(myResultModel);
        JScrollPane scroll = new JScrollPane(table);
        p.add(scroll, BorderLayout.CENTER);

        JButton back = new JButton("Back to Dashboard");
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.CENTER));
        bottom.add(back);
        p.add(bottom, BorderLayout.SOUTH);

        // Load only this candidate’s results
        if (loggedInEmail != null) {
            try {
                List<String> lines = Files.readAllLines(Paths.get(RESULTS_FILE));
                for (String l : lines) {
                    if (l.trim().isEmpty()) continue;
                    String[] parts = l.split("\\|", -1);
                    if (parts.length < 6) continue;
                    String rEmail = parts[1];
                    if (rEmail.equalsIgnoreCase(loggedInEmail)) {
                        myResultModel.addRow(new Object[]{parts[0], parts[3], parts[4], parts[5]});
                    }
                }
            } catch (Exception e) {
                showError("Error loading results: " + e.getMessage());
            }
        } else {
            // no logged in candidate
            myResultModel.addRow(new Object[]{"-", "-", "-", "No candidate logged in"});
        }

        back.addActionListener(e -> cardLayout.show(mainPanel, "CandidateDash"));

        return p;
    }

    // ---------- Utilities ----------
    private JPanel getPanelByName(String name) {
        for (Component comp : mainPanel.getComponents()) {
            if (comp instanceof JPanel && name.equals(comp.getName())) return (JPanel) comp;
            // special-case wrapper created earlier
            if (comp instanceof JPanel && "TestWrapper".equals(((JPanel) comp).getName()) && "TestWrapper".equals(name)) return (JPanel) comp;
        }
        // fallback: return null
        return null;
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.ERROR_MESSAGE);
    }

    // ---------- Data classes ----------
    static class Question {
        String id, questionText, optionA, optionB, optionC, optionD, correct;
        Question(String id, String q, String a, String b, String c, String d, String correct) {
            this.id = id;
            this.questionText = q;
            this.optionA = a;
            this.optionB = b;
            this.optionC = c;
            this.optionD = d;
            this.correct = correct.trim().toUpperCase();
        }
    }
}
