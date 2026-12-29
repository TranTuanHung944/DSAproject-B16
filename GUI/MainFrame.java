package GUI;

import Core.Core.FenwickTree;
import Core.Core.NaiveSum;
import Core.Core.PrefixSum;
import Core.Core.RangeSum;
import Core.Core.SegmentTree;
import Core.SegmentTreeAnalytics;
import Core.SegmentTreeAnalytics.DayStat;
import bench.BenchmarkRunner;
import bench.BenchmarkRunner.BenchmarkResult;
import bench.BenchmarkRunner.Operation;
import bench.BenchmarkRunner.RangeLength;
import bench.BenchmarkRunner.WorkloadType;
import java.awt.*;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableModel;

public class MainFrame extends JFrame {
    private RangeSum naive;
    private RangeSum prefix;
    private RangeSum fenwick;
    private RangeSum segTree;
    private SegmentTreeAnalytics analytics;
    private long[] rawValues = new long[1];

    // Controls - Interactive
    private JComboBox<String> algoSelector;
    private JTextField sizeField;
    private JTextField rangeLField;
    private JTextField rangeRField;
    private JTextField editDayField;
    private JTextField editValField;

    // Controls - Day Lookup
    private JTextField lookupDayField;
    private JLabel lookupResultLabel;

    // Controls - Benchmark
    private JComboBox<WorkloadType> workloadSelector;
    private JComboBox<RangeLength> rangeLenSelector;
    private JSpinner repeatsSpinner;
    private JButton runBenchBtn;
    private JButton exportCsvBtn;
    private List<BenchmarkResult> lastBenchResults = new ArrayList<>();

    // Workspace
    private SalesChartPanel chartPanel;
    private SalesTableModel salesTableModel;
    private JTable salesTable;
    private DefaultTableModel benchTableModel;
    private DefaultTableModel top10TableModel;
    private JLabel maxDayLabel;
    private JLabel minDayLabel;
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
        setSize(1320, 820);
        setMinimumSize(new Dimension(1120, 740));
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
        segTree = new SegmentTree();
        analytics = new SegmentTreeAnalytics();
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
        JLabel subtitle = new JLabel("Core + SegmentTree Analytics + BenchmarkRunner + Live GUI");
        subtitle.setForeground(new Color(148, 163, 184));
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 12));
        header.add(title, BorderLayout.WEST);
        header.add(subtitle, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        JScrollPane leftScroll = new JScrollPane(buildLeftControlPanel());
        leftScroll.setBorder(null);
        leftScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        leftScroll.setPreferredSize(new Dimension(320, 0));

        root.add(leftScroll, BorderLayout.WEST);
        root.add(buildCenterWorkspace(), BorderLayout.CENTER);
        root.add(buildRightEvidencePanel(), BorderLayout.EAST);
    }

    private JPanel buildLeftControlPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(203, 213, 225)),
                new EmptyBorder(10, 12, 10, 12)
        ));

        // 1. Algorithm Selection
        panel.add(createSectionLabel("1. ACTIVE DATA STRUCTURE"));
        algoSelector = new JComboBox<>(new String[]{
                "Segment Tree",
                "Fenwick Tree (BIT)",
                "Prefix Sum Array",
                "Naive (Oracle)"
        });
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
        panel.add(Box.createVerticalStrut(10));

        // 5. Segment Tree Analytics Extension
        panel.add(createSectionLabel("5. SEGMENT TREE ANALYTICS"));
        JButton analyticsBtn = styleButton("Find Min / Max & Top 10 in [L, R]", new Color(109, 40, 217), Color.WHITE);
        analyticsBtn.addActionListener(e -> runSegmentTreeAnalytics());
        panel.add(analyticsBtn);
        panel.add(Box.createVerticalStrut(10));

        // 6. Benchmark Suite
        panel.add(createSectionLabel("6. BENCHMARK SUITE (100K OPS)"));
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
        chartPanel.setPreferredSize(new Dimension(0, 290));
        center.add(chartPanel, BorderLayout.NORTH);

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setResizeWeight(0.38);
        splitPane.setBorder(null);

        // Left: Full 100k+ Daily Sales Records + Quick Day Lookup
        JPanel tableContainer = new JPanel(new BorderLayout(4, 6));
        tableContainer.setBackground(Color.WHITE);
        tableContainer.setBorder(BorderFactory.createTitledBorder("Daily Sales Records (Full Dataset - 100k+ rows supported)"));

        JPanel lookupBar = new JPanel(new BorderLayout(6, 0));
        lookupBar.setBorder(new EmptyBorder(4, 6, 4, 6));
        lookupBar.setBackground(new Color(248, 250, 252));
        lookupBar.add(new JLabel("Jump/Lookup Day X:"), BorderLayout.WEST);
        lookupDayField = new JTextField();
        lookupBar.add(lookupDayField, BorderLayout.CENTER);
        JButton lookupBtn = new JButton("Find");
        lookupBtn.addActionListener(e -> lookupSpecificDay());
        lookupBar.add(lookupBtn, BorderLayout.EAST);

        lookupResultLabel = new JLabel("Value: -");
        lookupResultLabel.setFont(new Font("SansSerif", Font.BOLD, 11));
        lookupResultLabel.setForeground(new Color(15, 118, 110));
        lookupResultLabel.setBorder(new EmptyBorder(0, 6, 4, 6));

        JPanel topLookup = new JPanel(new BorderLayout());
        topLookup.setOpaque(false);
        topLookup.add(lookupBar, BorderLayout.NORTH);
        topLookup.add(lookupResultLabel, BorderLayout.SOUTH);

        salesTableModel = new SalesTableModel();
        salesTable = new JTable(salesTableModel);
        salesTable.setRowHeight(23);
        JScrollPane tableScroll = new JScrollPane(salesTable);

        tableContainer.add(topLookup, BorderLayout.NORTH);
        tableContainer.add(tableScroll, BorderLayout.CENTER);

        // Right tabs: Log | Benchmark | Segment Tree Analytics (Min/Max/Top 10)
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

        // Analytics Tab
        JPanel analyticsPanel = new JPanel(new BorderLayout(8, 8));
        analyticsPanel.setBackground(Color.WHITE);
        analyticsPanel.setBorder(new EmptyBorder(8, 8, 8, 8));

        JPanel minMaxGrid = new JPanel(new GridLayout(1, 2, 8, 0));
        minMaxGrid.setOpaque(false);
        maxDayLabel = new JLabel("-");
        minDayLabel = new JLabel("-");
        minMaxGrid.add(createMetricCard("HIGHEST SALES DAY (MAX)", maxDayLabel, new Color(236, 253, 245), new Color(21, 128, 61)));
        minMaxGrid.add(createMetricCard("LOWEST SALES DAY (MIN)", minDayLabel, new Color(254, 242, 242), new Color(185, 28, 28)));

        top10TableModel = new DefaultTableModel(new String[]{"Rank", "Day Index", "Sales Value"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable top10Table = new JTable(top10TableModel);
        top10Table.setRowHeight(24);
        JScrollPane top10Scroll = new JScrollPane(top10Table);
        top10Scroll.setBorder(BorderFactory.createTitledBorder("Top 10 Highest Sales Days in [L, R] (Segment Tree)"));

        analyticsPanel.add(minMaxGrid, BorderLayout.NORTH); 
        analyticsPanel.add(top10Scroll, BorderLayout.CENTER);

        bottomRightTabs = new JTabbedPane();
        bottomRightTabs.addTab("Execution & Progress Log", logScroll);
        bottomRightTabs.addTab("Benchmark Results", benchScroll);
        bottomRightTabs.addTab("Analytics (Min/Max/Top 10)", analyticsPanel);

        splitPane.setLeftComponent(tableContainer);
        splitPane.setRightComponent(bottomRightTabs);
        center.add(splitPane, BorderLayout.CENTER);

        return center;
    }

    private JPanel buildRightEvidencePanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setPreferredSize(new Dimension(240, 0));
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

    // ================= VIRTUAL TABLE MODEL (HIỂN THỊ 100K+ DÒNG MƯỢT MÀ) =================

    private class SalesTableModel extends AbstractTableModel {
        private final String[] cols = {"Day", "Sales Value", "In [L, R]"};

        @Override
        public int getRowCount() {
            return (rawValues == null || rawValues.length <= 1) ? 0 : rawValues.length - 1;
        }

        @Override
        public int getColumnCount() {
            return cols.length;
        }

        @Override
        public String getColumnName(int column) {
            return cols[column];
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            int day = rowIndex + 1;
            return switch (columnIndex) {
                case 0 -> "Day " + day;
                case 1 -> String.format("%,d", rawValues[day]);
                case 2 -> (day >= currentL && day <= currentR) ? "YES" : "";
                default -> "";
            };
        }
    }

    // ================= INTERACTIVE HANDLERS =================

    private RangeSum getActiveAlgorithm() {
        int idx = algoSelector.getSelectedIndex();
        return switch (idx) {
            case 0 -> segTree;
            case 1 -> fenwick;
            case 2 -> prefix;
            default -> naive;
        };
    }

    private void loadSampleScenario() {
        long[] sample = {5, 2, 7, 3, 4};
        sizeField.setText("5");
        rangeLField.setText("2");
        rangeRField.setText("4");
        editDayField.setText("3");
        editValField.setText("10");
        lookupDayField.setText("3");
        lastEditedDay = -1;

        buildAllStructures(sample);
        log(">> Loaded 5-day catalog scenario: [5, 2, 7, 3, 4]");
        executeQuery(true);
        runSegmentTreeAnalytics(false);
    }

    private void generateRandomDataset() {
        try {
            int n = Integer.parseInt(sizeField.getText().trim());
            if (n < 1 || n > 1_000_000) {
                JOptionPane.showMessageDialog(this, "Please enter N between 1 and 1,000,000.");
                return;
            }
            long[] values = BenchmarkRunner.generateInitialData(n, 42L);
            lastEditedDay = -1;
            buildAllStructures(values);

            int defL = Math.max(1, n / 4);
            int defR = Math.max(defL, (n * 3) / 4);
            rangeLField.setText(String.valueOf(defL));
            rangeRField.setText(String.valueOf(defR));
            editDayField.setText(String.valueOf((defL + defR) / 2));
            lookupDayField.setText(String.valueOf(Math.min(n, 11000)));

            log(">> Generated dataset with N = " + n + " days (seed = 42).");
            executeQuery(true);
            runSegmentTreeAnalytics(false);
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
        segTree.build(values);
        analytics.build(values);

        updateMemoryEvidence();
        salesTableModel.fireTableDataChanged();
    }

    private void lookupSpecificDay() {
        try {
            int n = rawValues.length - 1;
            int day = Integer.parseInt(lookupDayField.getText().trim());
            if (day < 1 || day > n) {
                JOptionPane.showMessageDialog(this, "Vui lòng nhập ngày từ 1 đến " + n);
                return;
            }
            long val = rawValues[day];
            lookupResultLabel.setText(String.format("Day %,d  ->  Sales Value = %,d", day, val));
            int row = day - 1;
            salesTable.setRowSelectionInterval(row, row);
            salesTable.scrollRectToVisible(salesTable.getCellRect(row, 0, true));
            log(String.format("[LOOKUP] Day %,d = %,d", day, val));
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Vui lòng nhập số nguyên hợp lệ.");
        }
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
            salesTableModel.fireTableDataChanged();
            if (l >= 1 && l <= salesTableModel.getRowCount()) {
                salesTable.scrollRectToVisible(salesTable.getCellRect(l - 1, 0, true));
            }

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

            segTree.resetOps();
            long tSeg0 = System.nanoTime();
            segTree.update(day, newVal);
            long tSeg = System.nanoTime() - tSeg0;

            analytics.update(day, newVal);

            long oldVal = rawValues[day];
            rawValues[day] = newVal;
            lastEditedDay = day;

            RangeSum active = getActiveAlgorithm();
            long activeOps = active.getOpsCount();
            long activeTime = (active == segTree) ? tSeg : (active == fenwick ? tFenwick : (active == prefix ? tPrefix : 100));

            updateOpsLabel.setText(String.format("%,d ops", activeOps));
            updateTimeLabel.setText(String.format("%,d ns", activeTime));

            log(String.format("[UPDATE] Day %d: %,d -> %,d | SegTree: %d ops | Fenwick: %d ops | Prefix: %,d ops",
                    day, oldVal, newVal, segTree.getOpsCount(), fenwick.getOpsCount(), prefix.getOpsCount()));

            executeQuery(false);
            runSegmentTreeAnalytics(false);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Update Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ================= SEGMENT TREE ANALYTICS EXTENSION =================

    private void runSegmentTreeAnalytics() {
        runSegmentTreeAnalytics(true);
    }

    private void runSegmentTreeAnalytics(boolean switchTab) {
        try {
            int l = Integer.parseInt(rangeLField.getText().trim());
            int r = Integer.parseInt(rangeRField.getText().trim());

            long t0 = System.nanoTime();
            DayStat maxStat = analytics.queryMax(l, r);
            DayStat minStat = analytics.queryMin(l, r);
            List<DayStat> top10 = analytics.queryTopK(l, r, 10);
            long elapsedUs = (System.nanoTime() - t0) / 1000;

            maxDayLabel.setText(String.format("Day %,d  (%,d)", maxStat.day, maxStat.value));
            minDayLabel.setText(String.format("Day %,d  (%,d)", minStat.day, minStat.value));

            top10TableModel.setRowCount(0);
            for (int i = 0; i < top10.size(); i++) {
                DayStat s = top10.get(i);
                top10TableModel.addRow(new Object[]{"#" + (i + 1), "Day " + s.day, String.format("%,d", s.value)});
            }

            if (switchTab) {
                bottomRightTabs.setSelectedIndex(2);
                log(String.format("[ANALYTICS] [%d, %d] Max=Day %d (%,d) | Min=Day %d (%,d) | Top-%d found in %,d us",
                        l, r, maxStat.day, maxStat.value, minStat.day, minStat.value, top10.size(), elapsedUs));
            }
        } catch (Exception ex) {
            if (switchTab) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Analytics Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // ================= BENCHMARK INTEGRATION =================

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
        bottomRightTabs.setSelectedIndex(0);
        log("\n=== START BENCHMARK: " + scenarioName + " | N=" + n + " | Ops=" + numOps + " | Repeats=" + repeats + " ===");

        SwingWorker<List<BenchmarkResult>, String> worker = new SwingWorker<>() {
            @Override
            protected List<BenchmarkResult> doInBackground() {
                List<Operation> ops = BenchmarkRunner.generateWorkload(n, numOps, wt, rl, seed);
                return BenchmarkRunner.runBenchmark(scenarioName, initialCopy, ops, repeats, seed, this::publish);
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
                    bottomRightTabs.setSelectedIndex(1);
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
        long bytes = switch (idx) {
            case 0 -> 8L * Math.max(2, 2 * n); // SegmentTree
            case 1, 2 -> 2L * 8L * (n + 1);    // Fenwick & PrefixSum
            default -> 8L * (n + 1);           // Naive
        };
        if (bytes < 1024) {
            memoryLabel.setText(bytes + " Bytes");
        } else {
            memoryLabel.setText(String.format("%.2f KB", bytes / 1024.0));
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
        btn.setOpaque(true);
        btn.setContentAreaFilled(true);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        btn.setPreferredSize(new Dimension(250, 32));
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

        valueLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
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