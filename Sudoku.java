import java.awt.*;
import javax.swing.*;
import java.util.*;
import java.util.List;
import java.util.ArrayList;
import java.util.Collections;
import javax.swing.Timer;

public class Sudoku extends AbstractGame implements Validatable {

    private JFrame frame;
    private JPanel boardPanel;
    private JPanel controlPanel;
    private JLabel statusLabel;

    private Tile[][] tiles = new Tile[9][9];
    private Tile selectedTile = null;
    private boolean noteMode = false;
    private int errors = 0;

    // ── Timer ─────────────────────────────────────────────────────────────────
    private Timer gameTimer;
    private int elapsedSeconds = 0;
    private JLabel timerLabel;

    private String[] solution;
    private String[] puzzle;

    private final String[] baseSolution = {
            "123456789",
            "456789123",
            "789123456",
            "214365897",
            "365897214",
            "897214365",
            "531642978",
            "642978531",
            "978531642"
    };

    public Sudoku() {
        super("Sudoku Game");
    }

    // ── startGame() เดิม ──────────────────────────────────────────────────────
    @Override
    public void startGame() {
        frame = new JFrame(gameName);
        setupFrame("Errors: 0");
    }

    // ── OVERLOADING: startGame(String playerName) ─────────────────────────────
    public void startGame(String playerName) {
        frame = new JFrame(gameName + " - Player: " + playerName);
        setupFrame(playerName + " | Errors: 0");
    }

    // helper ที่ทั้งสอง startGame ใช้ร่วมกัน
    private void setupFrame(String statusText) {
        frame.setSize(600, 750);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout());

        // Panel แสดง Errors + Timer
        JPanel topPanel = new JPanel(new GridLayout(1, 2));

        statusLabel = new JLabel(statusText, JLabel.CENTER);
        statusLabel.setFont(new Font("Arial", Font.BOLD, 22));

        timerLabel = new JLabel("Time: 00:00", JLabel.CENTER);
        timerLabel.setFont(new Font("Arial", Font.BOLD, 22));
        timerLabel.setForeground(new Color(0, 100, 200));

        topPanel.add(statusLabel);
        topPanel.add(timerLabel);
        frame.add(topPanel, BorderLayout.NORTH);

        boardPanel = new JPanel(new GridLayout(9, 9));
        generateBoard(40);
        initializeBoard();
        frame.add(boardPanel, BorderLayout.CENTER);

        controlPanel = new JPanel(new GridLayout(2, 6));
        initializeControls();
        frame.add(controlPanel, BorderLayout.SOUTH);

        setupKeyBindings();
        startTimer();
        frame.setVisible(true);
    }

    // ── Keyboard Input ────────────────────────────────────────────────────────
    private void setupKeyBindings() {
        JPanel contentPane = (JPanel) frame.getContentPane();
        contentPane.setFocusable(true);
        contentPane.requestFocusInWindow();

        InputMap im = contentPane.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = contentPane.getActionMap();

        // ตัวเลข 1–9: พิมพ์ใส่ช่องที่เลือก
        for (int i = 1; i <= 9; i++) {
            final String val = String.valueOf(i);
            im.put(KeyStroke.getKeyStroke(val.charAt(0)), "num" + val);
            // รองรับ numpad ด้วย
            im.put(KeyStroke.getKeyStroke("NUMPAD" + val), "num" + val);
            am.put("num" + val, new AbstractAction() {
                @Override public void actionPerformed(java.awt.event.ActionEvent e) {
                    handleNumber(val);
                }
            });
        }

        // Backspace / Delete: ลบตัวเลขในช่องที่เลือก
        im.put(KeyStroke.getKeyStroke("BACK_SPACE"), "delete");
        im.put(KeyStroke.getKeyStroke("DELETE"), "delete");
        am.put("delete", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) {
                if (selectedTile != null && selectedTile.isEnabled()) {
                    selectedTile.setText("");
                    selectedTile.setForeground(Color.BLACK);
                }
            }
        });

        // Arrow keys: เลื่อนช่องที่เลือก
        int[][] dirs = {{-1,0},{1,0},{0,-1},{0,1}};
        String[] keys = {"UP","DOWN","LEFT","RIGHT"};
        for (int d = 0; d < 4; d++) {
            final int dr = dirs[d][0], dc = dirs[d][1];
            im.put(KeyStroke.getKeyStroke(keys[d]), "move" + keys[d]);
            am.put("move" + keys[d], new AbstractAction() {
                @Override public void actionPerformed(java.awt.event.ActionEvent e) {
                    if (selectedTile == null) {
                        selectedTile = tiles[0][0];
                    } else {
                        int nr = Math.max(0, Math.min(8, selectedTile.row + dr));
                        int nc = Math.max(0, Math.min(8, selectedTile.col + dc));
                        selectedTile = tiles[nr][nc];
                    }
                    highlightSelection(selectedTile);
                }
            });
        }
    }

    @Override
    public void resetGame() {
        errors = 0;
        statusLabel.setText("Errors: 0");

        // reset timer
        elapsedSeconds = 0;
        timerLabel.setText("Time: 00:00");
        if (gameTimer != null) gameTimer.stop();
        startTimer();

        generateBoard(40);

        boardPanel.removeAll();
        initializeBoard();
        boardPanel.revalidate();
        boardPanel.repaint();
    }

    // ── Timer methods ─────────────────────────────────────────────────────────
    private void startTimer() {
        elapsedSeconds = 0;
        gameTimer = new Timer(1000, e -> {
            elapsedSeconds++;
            timerLabel.setText("Time: " + formatTime(elapsedSeconds));
        });
        gameTimer.start();
    }

    private String formatTime(int totalSeconds) {
        int minutes = totalSeconds / 60;
        int seconds = totalSeconds % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }

    // ── OVERLOADING: generateBoard(int blanks) — สุ่มแบบ random ปกติ ──────────
    public void generateBoard(int blanks) {
        generateBoard(blanks, new Random().nextLong());
    }

    // ── OVERLOADING: generateBoard(int blanks, long seed) — กำหนด seed ได้ ────
    public void generateBoard(int blanks, long seed) {
        solution = baseSolution.clone();
        Random rand = new Random(seed);

        // สลับแถว
        for (int block = 0; block < 3; block++) {
            int r1 = rand.nextInt(3) + block * 3;
            int r2 = rand.nextInt(3) + block * 3;
            String temp = solution[r1];
            solution[r1] = solution[r2];
            solution[r2] = temp;
        }

        // สลับคอลัมน์
        for (int block = 0; block < 3; block++) {
            int c1 = rand.nextInt(3) + block * 3;
            int c2 = rand.nextInt(3) + block * 3;
            for (int r = 0; r < 9; r++) {
                char[] row = solution[r].toCharArray();
                char temp = row[c1];
                row[c1] = row[c2];
                row[c2] = temp;
                solution[r] = new String(row);
            }
        }

        // สลับตัวเลข
        List<Character> numbers = new ArrayList<>();
        for (char i = '1'; i <= '9'; i++) numbers.add(i);
        Collections.shuffle(numbers, rand);
        for (int r = 0; r < 9; r++) {
            char[] row = solution[r].toCharArray();
            for (int c = 0; c < 9; c++) {
                row[c] = numbers.get(row[c] - '1');
            }
            solution[r] = new String(row);
        }

        puzzle = solution.clone();
        int removed = 0;
        while (removed < blanks) {
            int r = rand.nextInt(9);
            int c = rand.nextInt(9);
            if (puzzle[r].charAt(c) != '-') {
                char[] row = puzzle[r].toCharArray();
                row[c] = '-';
                puzzle[r] = new String(row);
                removed++;
            }
        }
    }

    private void initializeBoard() {
        boardPanel.setBackground(new Color(240, 244, 250));
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {

                Tile tile = new Tile(r, c);
                tiles[r][c] = tile;

                // สีสลับ block
                if ((r / 3 + c / 3) % 2 == 0) {
                    tile.setBackground(Color.WHITE);
                } else {
                    tile.setBackground(new Color(220, 235, 255));
                }

                // เส้นคั่น
                int top    = (r % 3 == 0) ? 3 : 1;
                int left   = (c % 3 == 0) ? 3 : 1;
                int bottom = (r == 8)      ? 3 : 1;
                int right  = (c == 8)      ? 3 : 1;

                tile.setBorder(BorderFactory.createMatteBorder(
                        top, left, bottom, right, Color.BLACK));

                char ch = puzzle[r].charAt(c);
                if (ch != '-') {
                    tile.setText(String.valueOf(ch));
                    tile.setEnabled(false);
                    tile.setBackground(new Color(200, 200, 200));
                }

                tile.addActionListener(e -> {
                    selectedTile = tile;
                    highlightSelection(tile);
                });

                boardPanel.add(tile);
            }
        }
    }

    private void highlightSelection(Tile tile) {
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                Tile t = tiles[r][c];
                if (!t.isEnabled()) {
                    t.setBackground(new Color(200, 200, 200));
                } else if ((r / 3 + c / 3) % 2 == 0) {
                    t.setBackground(Color.WHITE);
                } else {
                    t.setBackground(new Color(220, 235, 255));
                }
            }
        }
        if (tile.isEnabled()) {
            tile.setBackground(new Color(255, 255, 170));
        }
    }

    private void initializeControls() {
        for (int i = 1; i <= 9; i++) {
            JButton btn = new JButton(String.valueOf(i));
            btn.setFocusPainted(false);
            btn.setBackground(new Color(100, 149, 237));
            btn.setForeground(Color.WHITE);
            btn.setFont(new Font("Arial", Font.BOLD, 16));
            btn.addActionListener(e -> handleNumber(btn.getText()));
            controlPanel.add(btn);
        }

        JButton deleteBtn = new JButton("Delete");
        deleteBtn.setBackground(new Color(220, 53, 69));
        deleteBtn.setForeground(Color.WHITE);
        deleteBtn.setFocusPainted(false);
        deleteBtn.addActionListener(e -> {
            if (selectedTile != null && selectedTile.isEnabled()) {
                selectedTile.setText("");
                selectedTile.setForeground(Color.BLACK);
            }
        });
        controlPanel.add(deleteBtn);

        JButton noteBtn = new JButton("Note");
        noteBtn.setFocusPainted(false);
        noteBtn.addActionListener(e -> {
            noteMode = !noteMode;
            noteBtn.setBackground(noteMode ? Color.GREEN : null);
        });
        controlPanel.add(noteBtn);

        JButton resetBtn = new JButton("Reset");
        resetBtn.setBackground(new Color(40, 167, 69));
        resetBtn.setForeground(Color.WHITE);
        resetBtn.setFocusPainted(false);
        resetBtn.addActionListener(e -> resetGame());
        controlPanel.add(resetBtn);
    }

    private void handleNumber(String value) {
        if (selectedTile == null || !selectedTile.isEnabled()) return;

        int r = selectedTile.row;
        int c = selectedTile.col;

        if (noteMode) {
            selectedTile.setFont(new Font("Arial", Font.PLAIN, 12));
            selectedTile.setText(value);
        } else {
            if (isValidMove(r, c, value)) {
                selectedTile.setFont(new Font("Arial", Font.BOLD, 18));
                selectedTile.setForeground(new Color(0, 128, 0));
                selectedTile.setText(value);
                checkWin();
            } else {
                selectedTile.setForeground(Color.RED);
                selectedTile.setText(value);
                errors++;
                statusLabel.setText("Errors: " + errors);
            }
        }
    }

    @Override
    public boolean isValidMove(int row, int col, String value) {
        return String.valueOf(solution[row].charAt(col)).equals(value);
    }

    private void checkWin() {
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                if (tiles[r][c].isEnabled()) {
                    if (!tiles[r][c].getText().equals(
                            String.valueOf(solution[r].charAt(c)))) {
                        return;
                    }
                }
            }
        }
        JOptionPane.showMessageDialog(frame,
                "You Win!\nTime: " + formatTime(elapsedSeconds) +
                        "  |  Errors: " + errors);
        gameTimer.stop();
    }

    class Tile extends JButton {
        int row, col;

        Tile(int r, int c) {
            this.row = r;
            this.col = c;
            setFont(new Font("Arial", Font.BOLD, 18));
            setFocusPainted(false);
        }
    }
}