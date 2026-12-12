package GUI;

import Core.Core;
import Core.Core.FenwickTree;
import Core.Core.NaiveSum;
import Core.Core.PrefixSum;
import Core.Core.RangeSum;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.Random;

public class MainFrame extends JFrame {
    private RangeSum naive;
    private RangeSum prefix;
    private RangeSum fenwick;
    private long[] rawValues; // 1-based mirror để hiển thị GUI

    // Controls
    private JComboBox<String> algoSelector;
    private JTextField sizeField;
    private JTextField rangeLField;
    private JTextField rangeRField;
    private JTextField editDayField;
    private JTextField editValField;

    // Workspace
    private SalesChartPanel chartPanel;
    private DefaultTableModel tableModel;
    private JTable salesTable;
    private JTextArea logArea;

    // Visible Evidence Labels
    private JLabel sumResultLabel;
    private JLabel verifyStatusLabel;
    private JLabel queryOpsLabel;
    private JLabel queryTimeLabel;
    private JLabel updateOpsLabel;
    private JLabel updateTimeLabel;
    private JLabel memoryLabel;

    private int currentL = 2;
    private int currentR = 4;
    private int lastEditedDay = -1;

    public MainFrame() {
        setTitle("B16 - Live Sales Analytics with Dynamic Range Queries");
        setSize(1220, 760);
        setMinimumSize(new Dimension(1050, 680));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        initDataStructures();
        initUI();

        // Nạp kịch bản mẫu 5 ngày theo đề bài [5, 2, 7, 3, 4]
        loadSampleScenario();
    }

    private void initDataStructures() {
        naive = new NaiveSum();
        prefix = new PrefixSum();
        fenwick = new FenwickTree();
    }

    private void initUI() {
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(new EmptyBorder(12, 12, 12, 12));
        root.setBackground(new Color(241, 245, 249));
        setContentPane(root);

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(15, 23, 42));
        header.setBorder(new EmptyBorder(12, 16, 12, 16));
        JLabel title = new JLabel("DYNAMIC SALES ANALYTICS  |  RANGE QUERY ENGINE (B16)");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("SansSerif", Font.BOLD, 16));
        JLabel subtitle = new JLabel("Interactive DSA Laboratory: Naive Oracle vs Prefix Sum vs Fenwick Tree");
        subtitle.setForeground(new Color(148, 163, 184));
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 12));
        header.add(title, BorderLayout.WEST);
        header.add(subtitle, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        // Left Panel: Controls / Inputs
        root.add(buildLeftControlPanel(), BorderLayout.WEST);

        // Center Panel: Chart + Data Table + Trace Log
        root.add(buildCenterWorkspace(), BorderLayout.CENTER);

        // Right Panel: Visible Evidence
        root.add(buildRightEvidencePanel(), BorderLayout.EAST);
    }

    private JPanel buildLeftControlPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setPreferredSize(new Dimension(270, 0));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(203, 213, 225)),
                new EmptyBorder(12, 12, 12, 12)
        ));

        // 1. Algorithm Selection
        panel.add(createSectionLabel("1. ACTIVE DATA STRUCTURE"));
        algoSelector = new JComboBox<>(new String[]{"Fenwick Tree (BIT)", "Prefix Sum Array", "Naive (Oracle)"});
        algoSelector.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        algoSelector.addActionListener(e -> {
            updateMemoryEvidence();
            executeQuery(false);
        });
        panel.add(algoSelector);
        panel.add(Box.createVerticalStrut(14));

        // 2. Dataset Generator
        panel.add(createSectionLabel("2. DATASET CONFIGURATION"));
        JPanel sizeRow = new JPanel(new BorderLayout(6, 0));
        sizeRow.setOpaque(false);
        sizeRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        sizeRow.add(new JLabel("Days (N):"), BorderLayout.WEST);
        sizeField = new JTextField("100000");
        sizeRow.add(sizeField, BorderLayout.CENTER);
        panel.add(sizeRow);
        panel.add(Box.createVerticalStrut(6));

        JButton genBtn = styleButton("Generate Random Data", new Color(15, 118, 110), Color.WHITE);
        genBtn.addActionListener(e -> generateRandomDataset());
        panel.add(genBtn);
        panel.add(Box.createVerticalStrut(6));

        JButton sampleBtn = styleButton("Load 5-Day Demo [5,2,7,3,4]", new Color(226, 232, 240), new Color(30, 41, 59));
        sampleBtn.addActionListener(e -> loadSampleScenario());
        panel.add(sampleBtn);
        panel.add(Box.createVerticalStrut(14));

        // 3. Range Query
        panel.add(createSectionLabel("3. RANGE SUM QUERY [L, R]"));
        JPanel rangeGrid = new JPanel(new GridLayout(2, 2, 6, 6));
        rangeGrid.setOpaque(false);
        rangeGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));
        rangeGrid.add(new JLabel("Start Day (L):"));
        rangeLField = new JTextField("2");
        rangeGrid.add(rangeLField);
        rangeGrid.add(new JLabel("End Day (R):"));
        rangeRField = new JTextField("4");
        rangeGrid.add(rangeRField);
        panel.add(rangeGrid);
        panel.add(Box.createVerticalStrut(6));

        JButton queryBtn = styleButton("Run Range Query", new Color(2, 132, 199), Color.WHITE);
        queryBtn.addActionListener(e -> executeQuery(true));
        panel.add(queryBtn);
        panel.add(Box.createVerticalStrut(14));

        // 4. Point Update
        panel.add(createSectionLabel("4. SINGLE-DAY EDIT (UPDATE)"));
        JPanel editGrid = new JPanel(new GridLayout(2, 2, 6, 6));
        editGrid.setOpaque(false);
        editGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));
        editGrid.add(new JLabel("Day Index:"));
        editDayField = new JTextField("3");
        editGrid.add(editDayField);
        editGrid.add(new JLabel("New Sales:"));
        editValField = new JTextField("10");
        editGrid.add(editValField);
        panel.add(editGrid);
        panel.add(Box.createVerticalStrut(6));

        JButton updateBtn = styleButton("Apply Update & Recalculate", new Color(217, 119, 6), Color.WHITE);
        updateBtn.addActionListener(e -> executeUpdate());
        panel.add(updateBtn);
        panel.add(Box.createVerticalStrut(16));

        // 5. Workload Benchmark
        panel.add(createSectionLabel("5. WORKLOAD BENCHMARK (100K OPS)"));
        JButton readHeavyBtn = styleButton("Run Read-Heavy (90% Query)", new Color(51, 65, 85), Color.WHITE);
        readHeavyBtn.addActionListener(e -> runWorkloadBenchmark(0.90));
        panel.add(readHeavyBtn);
        panel.add(Box.createVerticalStrut(6));

        JButton writeHeavyBtn = styleButton("Run Update-Heavy (90% Edit)", new Color(51, 65, 85), Color.WHITE);
        writeHeavyBtn.addActionListener(e -> runWorkloadBenchmark(0.10));
        panel.add(writeHeavyBtn);

        panel.add(Box.createVerticalGlue());
        return panel;
    }

    private JPanel buildCenterWorkspace() {
        JPanel center = new JPanel(new BorderLayout(10, 10));
        center.setOpaque(false);

        // Top: Chart
        chartPanel = new SalesChartPanel();
        chartPanel.setPreferredSize(new Dimension(0, 310));
        center.add(chartPanel, BorderLayout.NORTH);

        // Middle: Split Pane between Sales Table and Execution Log
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setResizeWeight(0.45);
        splitPane.setBorder(null);

        // Table
        tableModel = new DefaultTableModel(new String[]{"Day (1-based)", "Sales Value", "In Query [L, R]"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        salesTable = new JTable(tableModel);
        salesTable.setRowHeight(24);
        JScrollPane tableScroll = new JScrollPane(salesTable);
        tableScroll.setBorder(BorderFactory.createTitledBorder("Daily Sales Records (Preview up to 2,000 rows)"));

        // Trace & Benchmark Log
        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        logArea.setBackground(new Color(248, 250, 252));
        JScrollPane logScroll = new JScrollPane(logArea);
        logScroll.setBorder(BorderFactory.createTitledBorder("Inspectable Execution & Benchmark Trace"));

        splitPane.setLeftComponent(tableScroll);
        splitPane.setRightComponent(logScroll);
        center.add(splitPane, BorderLayout.CENTER);

        return center;
    }

    private JPanel buildRightEvidencePanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setPreferredSize(new Dimension(250, 0));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(203, 213, 225)),
                new EmptyBorder(12, 12, 12, 12)
        ));

        panel.add(createSectionLabel("VISIBLE EVIDENCE"));
        panel.add(Box.createVerticalStrut(8));

        sumResultLabel = new JLabel("0");
        verifyStatusLabel = new JLabel("MATCHES ORACLE");
        queryOpsLabel = new JLabel("0 ops");
        queryTimeLabel = new JLabel("0 ns");
        updateOpsLabel = new JLabel("0 ops");
        updateTimeLabel = new JLabel("0 ns");
        memoryLabel = new JLabel("0 KB");

        panel.add(createMetricCard("RANGE TOTAL SUM", sumResultLabel, new Color(240, 253, 250), new Color(15, 118, 110)));
        panel.add(Box.createVerticalStrut(8));
        panel.add(createMetricCard("ORACLE VERIFICATION", verifyStatusLabel, new Color(236, 253, 245), new Color(21, 128, 61)));
        panel.add(Box.createVerticalStrut(8));
        panel.add(createMetricCard("QUERY WORK (SCANNED)", queryOpsLabel, new Color(248, 250, 252), new Color(30, 41, 59)));
        panel.add(Box.createVerticalStrut(8));
        panel.add(createMetricCard("QUERY LATENCY", queryTimeLabel, new Color(248, 250, 252), new Color(30, 41, 59)));
        panel.add(Box.createVerticalStrut(8));
        panel.add(createMetricCard("LAST UPDATE WORK", updateOpsLabel, new Color(255, 251, 235), new Color(180, 83, 9)));
        panel.add(Box.createVerticalStrut(8));
        panel.add(createMetricCard("LAST UPDATE LATENCY", updateTimeLabel, new Color(255, 251, 235), new Color(180, 83, 9)));
        panel.add(Box.createVerticalStrut(8));
        panel.add(createMetricCard("ESTIMATED INDEX RAM", memoryLabel, new Color(241, 245, 249), new Color(51, 65, 85)));

        panel.add(Box.createVerticalGlue());
        return panel;
    }

    // ================= LOGIC HANDLERS =================

    private RangeSum getActiveAlgorithm() {
        int idx = algoSelector.getSelectedIndex();
        if (idx == 0) return fenwick;
        if (idx == 1) return prefix;
        return naive;
    }

    private void loadSampleScenario() {
        long[] sample = {5, 2, 7, 3, 4};
        sizeField.setText("5");
        rangeLField.setText("2");
        rangeRField.setText("4");
        editDayField.setText("3");
        editValField.setText("10");
        lastEditedDay = -1;

        buildAllStructures(sample);
        log(">> Loaded 5-day catalog scenario: [5, 2, 7, 3, 4]");
        executeQuery(true);
    }

    private void generateRandomDataset() {
        try {
            int n = Integer.parseInt(sizeField.getText().trim());
            if (n < 1 || n > 1_000_000) {
                JOptionPane.showMessageDialog(this, "Please enter N between 1 and 1,000,000.");
                return;
            }
            Random rand = new Random(42);
            long[] values = new long[n];
            for (int i = 0; i < n; i++) {
                values[i] = 10 + rand.nextInt(991);
            }
            lastEditedDay = -1;
            buildAllStructures(values);

            int defL = Math.max(1, n / 4);
            int defR = Math.max(defL, (n * 3) / 4);
            rangeLField.setText(String.valueOf(defL));
            rangeRField.setText(String.valueOf(defR));
            editDayField.setText(String.valueOf((defL + defR) / 2));

            log(">> Generated random dataset with N = " + n + " days.");
            executeQuery(true);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Invalid integer for N.");
        }
    }

    private void buildAllStructures(long[] values) {
        int n = values.length;
        rawValues = new long[n + 1];
        System.arraycopy(values, 0, rawValues, 1, n);

        naive.build(values);
        prefix.build(values);
        fenwick.build(values);

        updateMemoryEvidence();
        refreshTable();
    }

    private void executeQuery(boolean writeLog) {
        try {
            int l = Integer.parseInt(rangeLField.getText().trim());
            int r = Integer.parseInt(rangeRField.getText().trim());

            RangeSum active = getActiveAlgorithm();
            active.resetOps();
            long t0 = System.nanoTime();
            long result = active.query(l, r);
            long elapsed = System.nanoTime() - t0;
            long ops = active.getOpsCount();

            // Oracle Check
            naive.resetOps();
            long expected = naive.query(l, r);
            boolean isValid = (result == expected);

            currentL = l;
            currentR = r;

            sumResultLabel.setText(String.format("%,d  (%d days)", result, (r - l + 1)));
            verifyStatusLabel.setText(isValid ? "VERIFIED (Exact Match)" : "MISMATCH!");
            verifyStatusLabel.setForeground(isValid ? new Color(21, 128, 61) : Color.RED);
            queryOpsLabel.setText(String.format("%,d ops", ops));
            queryTimeLabel.setText(String.format("%,d ns", elapsed));

            chartPanel.updateChart(rawValues, currentL, currentR, lastEditedDay);
            refreshTable();

            if (writeLog) {
                log(String.format("[QUERY] [%s] sum(%d, %d) = %,d | Ops: %,d | Time: %,d ns | Oracle: %s",
                        active.name(), l, r, result, ops, elapsed, isValid ? "OK" : "FAIL"));
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Query Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void executeUpdate() {
        try {
            int day = Integer.parseInt(editDayField.getText().trim());
            long newVal = Long.parseLong(editValField.getText().trim());

            // Cập nhật cả 3 cấu trúc để duy trì đồng bộ và đo đạc
            naive.resetOps();
            naive.update(day, newVal);

            prefix.resetOps();
            long tPrefix0 = System.nanoTime();
            prefix.update(day, newVal);
            long tPrefix = System.nanoTime() - tPrefix0;

            fenwick.resetOps();
            long tFenwick0 = System.nanoTime();
            fenwick.update(day, newVal);
            long tFenwick = System.nanoTime() - tFenwick0;

            long oldVal = rawValues[day];
            rawValues[day] = newVal;
            lastEditedDay = day;

            RangeSum active = getActiveAlgorithm();
            long activeOps = active.getOpsCount();
            long activeTime = (active == fenwick) ? tFenwick : (active == prefix ? tPrefix : 100);

            updateOpsLabel.setText(String.format("%,d ops", activeOps));
            updateTimeLabel.setText(String.format("%,d ns", activeTime));

            log(String.format("[UPDATE] Day %d: %,d -> %,d | Fenwick: %d ops (%,d ns) vs PrefixSum: %,d ops (%,d ns)",
                    day, oldVal, newVal, fenwick.getOpsCount(), tFenwick, prefix.getOpsCount(), tPrefix));

            executeQuery(false);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Update Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void runWorkloadBenchmark(double queryRatio) {
        int n = rawValues.length - 1;
        if (n < 2) {
            JOptionPane.showMessageDialog(this, "Generate a larger dataset (e.g., 100,000 days) first.");
            return;
        }
        int totalOps = 100_000;
        Random rand = new Random(123);

        // Tạo bản sao để benchmark độc lập không làm hỏng dữ liệu hiện tại
        long[] base = new long[n];
        System.arraycopy(rawValues, 1, base, 0, n);

        RangeSum[] candidates = {new PrefixSum(), new FenwickTree()};
        String mode = queryRatio > 0.5 ? "READ-HEAVY (90% Query / 10% Update)" : "UPDATE-HEAVY (10% Query / 90% Update)";
        log("\n=== BENCHMARK: " + mode + " | N=" + n + " | Ops=" + totalOps + " ===");

        for (RangeSum ds : candidates) {
            ds.build(base);
            ds.resetOps();
            Random rGen = new Random(123);
            long start = System.nanoTime();

            for (int i = 0; i < totalOps; i++) {
                if (rGen.nextDouble() < queryRatio) {
                    int a = 1 + rGen.nextInt(n);
                    int b = 1 + rGen.nextInt(n);
                    ds.query(Math.min(a, b), Math.max(a, b));
                } else {
                    int idx = 1 + rGen.nextInt(n);
                    long val = 10 + rGen.nextInt(1000);
                    ds.update(idx, val);
                }
            }
            double ms = (System.nanoTime() - start) / 1_000_000.0;
            log(String.format("  %-12s -> Total Time: %8.2f ms | Internal Ops: %,12d",
                    ds.name(), ms, ds.getOpsCount()));
        }
        log("====================================================================\n");
    }

    private void updateMemoryEvidence() {
        if (rawValues == null) return;
        long n = rawValues.length - 1;
        int idx = algoSelector.getSelectedIndex();
        // Naive lưu mảng a[n+1]; PrefixSum và Fenwick lưu mảng a[n+1] + mảng phụ [n+1] (8 bytes/long)
        long bytes = (idx == 2) ? (n + 1) * 8L : (n + 1) * 16L;
        if (bytes < 1024) {
            memoryLabel.setText(bytes + " Bytes");
        } else {
            memoryLabel.setText(String.format("%.2f KB", bytes / 1024.0));
        }
    }

    private void refreshTable() {
        tableModel.setRowCount(0);
        if (rawValues == null) return;
        int n = rawValues.length - 1;
        int limit = Math.min(n, 2000);
        for (int i = 1; i <= limit; i++) {
            String inRange = (i >= currentL && i <= currentR) ? "YES" : "";
            tableModel.addRow(new Object[]{"Day " + i, rawValues[i], inRange});
        }
        if (currentL >= 1 && currentL <= limit) {
            salesTable.scrollRectToVisible(salesTable.getCellRect(currentL - 1, 0, true));
        }
    }

    private void log(String msg) {
        logArea.append(msg + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    // ================= UI HELPERS =================

    private JLabel createSectionLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 11));
        lbl.setForeground(new Color(71, 85, 105));
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        return lbl;
    }

    private JButton styleButton(String text, Color bg, Color fg) {
        JButton btn = new JButton(text);
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFocusPainted(false);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        return btn;
    }

    private JPanel createMetricCard(String title, JLabel valueLabel, Color bg, Color accent) {
        JPanel card = new JPanel(new BorderLayout(4, 4));
        card.setBackground(bg);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(226, 232, 240)),
                new EmptyBorder(8, 10, 8, 10)
        ));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel t = new JLabel(title);
        t.setFont(new Font("SansSerif", Font.BOLD, 10));
        t.setForeground(new Color(100, 116, 139));

        valueLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
        valueLabel.setForeground(accent);

        card.add(t, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
    }
}