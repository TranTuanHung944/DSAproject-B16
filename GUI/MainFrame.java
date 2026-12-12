package GUI;

import Core.Core.FenwickTree;
import Core.Core.NaiveSum;
import Core.Core.PrefixSum;
import Core.Core.RangeSum;
import bench.BenchmarkRunner;
import bench.BenchmarkRunner.BenchmarkResult;
import bench.BenchmarkRunner.Operation;
import bench.BenchmarkRunner.RangeLength;
import bench.BenchmarkRunner.WorkloadType;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class MainFrame extends JFrame {
    private RangeSum naive;
    private RangeSum prefix;
    private RangeSum fenwick;
    private long[] rawValues;

    // Controls - Interactive
    private JComboBox<String> algoSelector;
    private JTextField sizeField;
    private JTextField rangeLField;
    private JTextField rangeRField;
    private JTextField editDayField;
    private JTextField editValField;

    // Controls - Benchmark (kết nối với package bench)
    private JComboBox<WorkloadType> workloadSelector;
    private JComboBox<RangeLength> rangeLenSelector;
    private JSpinner repeatsSpinner;
    private JButton runBenchBtn;
    private JButton exportCsvBtn;
    private List<BenchmarkResult> lastBenchResults = new ArrayList<>();

    // Workspace
    private SalesChartPanel chartPanel;
    private DefaultTableModel salesTableModel;
    private JTable salesTable;
    private DefaultTableModel benchTableModel;
    private JTextArea logArea;
    private JTabbedPane bottomRightTabs;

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
        setSize(1280, 800);
        setMinimumSize(new Dimension(1100, 720));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        initDataStructures();
        initUI();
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
        JLabel subtitle = new JLabel("Core Engine + BenchmarkRunner + Live Visual Analytics");
        subtitle.setForeground(new Color(148, 163, 184));
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 12));
        header.add(title, BorderLayout.WEST);
        header.add(subtitle, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        root.add(buildLeftControlPanel(), BorderLayout.WEST);
        root.add(buildCenterWorkspace(), BorderLayout.CENTER);
        root.add(buildRightEvidencePanel(), BorderLayout.EAST);
    }

    private JPanel buildLeftControlPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setPreferredSize(new Dimension(285, 0));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(203, 213, 225)),
                new EmptyBorder(10, 12, 10, 12)
        ));

        // 1. Algorithm Selection
        panel.add(createSectionLabel("1. ACTIVE DATA STRUCTURE"));
        algoSelector = new JComboBox<>(new String[]{"Fenwick Tree (BIT)", "Prefix Sum Array", "Naive (Oracle)"});
        algoSelector.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        algoSelector.addActionListener(e -> {
            updateMemoryEvidence();
            executeQuery(false);
        });
        panel.add(algoSelector);
        panel.add(Box.createVerticalStrut(10));

        // 2. Dataset Generator
        panel.add(createSectionLabel("2. DATASET CONFIGURATION"));
        JPanel sizeRow = new JPanel(new BorderLayout(6, 0));
        sizeRow.setOpaque(false);
        sizeRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        sizeRow.add(new JLabel("Days (N):"), BorderLayout.WEST);
        sizeField = new JTextField("100000");
        sizeRow.add(sizeField, BorderLayout.CENTER);
        panel.add(sizeRow);
        panel.add(Box.createVerticalStrut(5));

        JButton genBtn = styleButton("Generate Random Data", new Color(15, 118, 110), Color.WHITE);
        genBtn.addActionListener(e -> generateRandomDataset());
        panel.add(genBtn);
        panel.add(Box.createVerticalStrut(5));

        JButton sampleBtn = styleButton("Load 5-Day Demo [5,2,7,3,4]", new Color(226, 232, 240), new Color(30, 41, 59));
        sampleBtn.addActionListener(e -> loadSampleScenario());
        panel.add(sampleBtn);
        panel.add(Box.createVerticalStrut(10));

        // 3. Range Query
        panel.add(createSectionLabel("3. RANGE SUM QUERY [L, R]"));
        JPanel rangeGrid = new JPanel(new GridLayout(2, 2, 6, 4));
        rangeGrid.setOpaque(false);
        rangeGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        rangeGrid.add(new JLabel("Start Day (L):"));
        rangeLField = new JTextField("2");
        rangeGrid.add(rangeLField);
        rangeGrid.add(new JLabel("End Day (R):"));
        rangeRField = new JTextField("4");
        rangeGrid.add(rangeRField);
        panel.add(rangeGrid);
        panel.add(Box.createVerticalStrut(5));

        JButton queryBtn = styleButton("Run Range Query", new Color(2, 132, 199), Color.WHITE);
        queryBtn.addActionListener(e -> executeQuery(true));
        panel.add(queryBtn);
        panel.add(Box.createVerticalStrut(10));

        // 4. Point Update
        panel.add(createSectionLabel("4. SINGLE-DAY EDIT (UPDATE)"));
        JPanel editGrid = new JPanel(new GridLayout(2, 2, 6, 4));
        editGrid.setOpaque(false);
        editGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        editGrid.add(new JLabel("Day Index:"));
        editDayField = new JTextField("3");
        editGrid.add(editDayField);
        editGrid.add(new JLabel("New Sales:"));
        editValField = new JTextField("10");
        editGrid.add(editValField);
        panel.add(editGrid);
        panel.add(Box.createVerticalStrut(5));

        JButton updateBtn = styleButton("Apply Update & Recalculate", new Color(217, 119, 6), Color.WHITE);
        updateBtn.addActionListener(e -> executeUpdate());
        panel.add(updateBtn);
        panel.add(Box.createVerticalStrut(12));

        // 5. Benchmark Suite (Kết nối trực tiếp với bench.BenchmarkRunner)
        panel.add(createSectionLabel("5. BENCHMARK SUITE (100K OPS)"));
        JPanel benchConfig = new JPanel(new GridLayout(3, 2, 6, 4));
        benchConfig.setOpaque(false);
        benchConfig.setMaximumSize(new Dimension(Integer.MAX_VALUE, 84));

        benchConfig.add(new JLabel("Workload:"));
        workloadSelector = new JComboBox<>(WorkloadType.values());
        benchConfig.add(workloadSelector);

        benchConfig.add(new JLabel("Range Len:"));
        rangeLenSelector = new JComboBox<>(RangeLength.values());
        benchConfig.add(rangeLenSelector);

        benchConfig.add(new JLabel("Repeats:"));
        repeatsSpinner = new JSpinner(new SpinnerNumberModel(BenchmarkRunner.DEFAULT_REPEATS, 1, 10, 1));
        benchConfig.add(repeatsSpinner);

        panel.add(benchConfig);
        panel.add(Box.createVerticalStrut(6));

        runBenchBtn = styleButton("Run Benchmark Scenario", new Color(51, 65, 85), Color.WHITE);
        runBenchBtn.addActionListener(e -> runBenchmarkAsync());
        panel.add(runBenchBtn);
        panel.add(Box.createVerticalStrut(5));

        exportCsvBtn = styleButton("Export Benchmark CSV", new Color(226, 232, 240), new Color(30, 41, 59));
        exportCsvBtn.setEnabled(false);
        exportCsvBtn.addActionListener(e -> exportBenchmarkCsv());
        panel.add(exportCsvBtn);

        panel.add(Box.createVerticalGlue());
        return panel;
    }

    private JPanel buildCenterWorkspace() {
        JPanel center = new JPanel(new BorderLayout(10, 10));
        center.setOpaque(false);

        chartPanel = new SalesChartPanel();
        chartPanel.setPreferredSize(new Dimension(0, 300));
        center.add(chartPanel, BorderLayout.NORTH);

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setResizeWeight(0.36);
        splitPane.setBorder(null);

        // Left table: Daily Sales Records
        salesTableModel = new DefaultTableModel(new String[]{"Day", "Sales Value", "In [L, R]"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        salesTable = new JTable(salesTableModel);
        salesTable.setRowHeight(23);
        JScrollPane tableScroll = new JScrollPane(salesTable);
        tableScroll.setBorder(BorderFactory.createTitledBorder("Daily Sales Records (Up to 2,000 rows)"));

        // Right tabs: Execution Log + Benchmark Result Table
        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        logArea.setBackground(new Color(248, 250, 252));
        JScrollPane logScroll = new JScrollPane(logArea);

        benchTableModel = new DefaultTableModel(new String[]{
                "Scenario", "Algorithm", "Query p50/p95 (ns)", "Update p50/p95 (ns)", "Total Ops", "RAM (KB)", "Verified"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable benchTable = new JTable(benchTableModel);
        benchTable.setRowHeight(25);
        JScrollPane benchScroll = new JScrollPane(benchTable);

        bottomRightTabs = new JTabbedPane();
        bottomRightTabs.addTab("Execution & Progress Log", logScroll);
        bottomRightTabs.addTab("Benchmark Results Table", benchScroll);

        splitPane.setLeftComponent(tableScroll);
        splitPane.setRightComponent(bottomRightTabs);
        center.add(splitPane, BorderLayout.CENTER);

        return center;
    }

    private JPanel buildRightEvidencePanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setPreferredSize(new Dimension(245, 0));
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

    // ================= INTERACTIVE HANDLERS =================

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
            // Dùng chung hàm sinh dữ liệu chuẩn của BenchmarkRunner
            long[] values = BenchmarkRunner.generateInitialData(n, 42L);
            lastEditedDay = -1;
            buildAllStructures(values);

            int defL = Math.max(1, n / 4);
            int defR = Math.max(defL, (n * 3) / 4);
            rangeLField.setText(String.valueOf(defL));
            rangeRField.setText(String.valueOf(defR));
            editDayField.setText(String.valueOf((defL + defR) / 2));

            log(">> Generated dataset with N = " + n + " days (seed = 42).");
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

    // ================= BENCHMARK INTEGRATION (bench.BenchmarkRunner) =================

    private void runBenchmarkAsync() {
        int n = rawValues.length - 1;
        if (n < 10) {
            JOptionPane.showMessageDialog(this, "Vui lòng nhấn 'Generate Random Data' (ví dụ N = 100000) trước khi chạy Benchmark.");
            return;
        }

        WorkloadType wt = (WorkloadType) workloadSelector.getSelectedItem();
        RangeLength rl = (RangeLength) rangeLenSelector.getSelectedItem();
        int repeats = (Integer) repeatsSpinner.getValue();
        int numOps = 100_000;
        long seed = 123L;
        String scenarioName = wt.name() + "_" + rl.name();

        long[] initialCopy = new long[n];
        System.arraycopy(rawValues, 1, initialCopy, 0, n);

        runBenchBtn.setEnabled(false);
        runBenchBtn.setText("Running Benchmark...");
        bottomRightTabs.setSelectedIndex(0); // Chuyển sang tab Log để xem tiến độ trực tiếp
        log("\n=== START BENCHMARK: " + scenarioName + " | N=" + n + " | Ops=" + numOps + " | Repeats=" + repeats + " ===");

        SwingWorker<List<BenchmarkResult>, String> worker = new SwingWorker<>() {
            @Override
            protected List<BenchmarkResult> doInBackground() {
                List<Operation> ops = BenchmarkRunner.generateWorkload(n, numOps, wt, rl, seed);
                return BenchmarkRunner.runBenchmark(
                        scenarioName,
                        initialCopy,
                        ops,
                        repeats,
                        seed,
                        this::publish // Đẩy progress message lên EDT an toàn
                );
            }

            @Override
            protected void process(List<String> chunks) {
                for (String msg : chunks) {
                    log("  " + msg);
                }
            }

            @Override
            protected void done() {
                try {
                    List<BenchmarkResult> results = get();
                    lastBenchResults.addAll(results);

                    for (BenchmarkResult r : results) {
                        benchTableModel.addRow(new Object[]{
                                r.scenarioName,
                                r.algorithmName,
                                String.format("%,d / %,d", r.queryP50Ns, r.queryP95Ns),
                                String.format("%,d / %,d", r.updateP50Ns, r.updateP95Ns),
                                String.format("%,d", r.totalOps()),
                                String.format("%.2f KB", r.memoryTheoreticalBytes / 1024.0),
                                r.isCorrect() ? "OK (0 err)" : "FAIL (" + r.mismatchCount + ")"
                        });
                    }

                    log("=== COMPLETED: " + scenarioName + " ===\n");
                    bottomRightTabs.setSelectedIndex(1); // Tự động mở tab bảng kết quả sau khi chạy xong
                    exportCsvBtn.setEnabled(true);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(MainFrame.this, "Benchmark error: " + ex.getMessage());
                } finally {
                    runBenchBtn.setEnabled(true);
                    runBenchBtn.setText("Run Benchmark Scenario");
                }
            }
        };

        worker.execute();
    }

    private void exportBenchmarkCsv() {
        if (lastBenchResults.isEmpty()) return;
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("benchmark_b16_gui.csv"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                BenchmarkRunner.exportCsv(lastBenchResults, chooser.getSelectedFile().getAbsolutePath());
                log(">> Exported " + lastBenchResults.size() + " benchmark rows to: " + chooser.getSelectedFile().getName());
                JOptionPane.showMessageDialog(this, "Xuất file CSV thành công!");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Lỗi xuất file CSV: " + ex.getMessage());
            }
        }
    }

    // ================= HELPERS =================

    private void updateMemoryEvidence() {
        if (rawValues == null) return;
        long n = rawValues.length - 1;
        int idx = algoSelector.getSelectedIndex();
        long bytes = (idx == 2) ? (n + 1) * 8L : (n + 1) * 16L;
        if (bytes < 1024) {
            memoryLabel.setText(bytes + " Bytes");
        } else {
            memoryLabel.setText(String.format("%.2f KB", bytes / 1024.0));
        }
    }

    private void refreshTable() {
        salesTableModel.setRowCount(0);
        if (rawValues == null) return;
        int n = rawValues.length - 1;
        int limit = Math.min(n, 2000);
        for (int i = 1; i <= limit; i++) {
            String inRange = (i >= currentL && i <= currentR) ? "YES" : "";
            salesTableModel.addRow(new Object[]{"Day " + i, rawValues[i], inRange});
        }
        if (currentL >= 1 && currentL <= limit) {
            salesTable.scrollRectToVisible(salesTable.getCellRect(currentL - 1, 0, true));
        }
    }

    private void log(String msg) {
        logArea.append(msg + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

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
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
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