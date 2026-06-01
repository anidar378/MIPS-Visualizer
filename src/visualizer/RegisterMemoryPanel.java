package visualizer;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.util.*;

public class RegisterMemoryPanel extends JPanel {

    private MIPSProcessor cpu;
    private JLabel stateLabel, cycleLabel, instrLabel;
    private JTable regTable, memTable;
    private DefaultTableModel regModel, memModel;
    private JLabel pcLabel, spLabel;

    private static final Color BG      = new Color(22, 27, 42);
    private static final Color PANEL_BG= new Color(28, 34, 52);
    private static final Color HDR_BG  = new Color(40, 52, 85);
    private static final Color HDR_FG  = new Color(180, 200, 255);
    private static final Color ROW_A   = new Color(30, 38, 58);
    private static final Color ROW_B   = new Color(26, 33, 50);
    private static final Color TEXT    = new Color(200, 215, 240);
    private static final Color VAL     = new Color(100, 220, 130);
    private static final Color CHANGED = new Color(255, 200, 60);
    private static final Color TITLE   = new Color(180, 200, 255);

    public RegisterMemoryPanel(MIPSProcessor cpu) {
        this.cpu = cpu;
        setBackground(BG);
        setLayout(new BorderLayout(0,0));
        buildUI();
    }

    private void buildUI() {
        // ── Status bar ────────────────────────────────────────────────
        JPanel statusBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 6));
        statusBar.setBackground(new Color(18, 22, 34));
        statusBar.setBorder(BorderFactory.createMatteBorder(0,0,1,0, new Color(60,80,120)));

        stateLabel = makeLabel("State: S0 (FETCH)", CHANGED, Font.BOLD, 13);
        cycleLabel = makeLabel("Cycle: 0",           TEXT,    Font.PLAIN, 12);
        instrLabel = makeLabel("Instruction: —",     VAL,     Font.PLAIN, 12);
        statusBar.add(stateLabel);
        statusBar.add(makeSep());
        statusBar.add(cycleLabel);
        statusBar.add(makeSep());
        statusBar.add(instrLabel);
        add(statusBar, BorderLayout.NORTH);

        // ── Tables area ───────────────────────────────────────────────
        JPanel tables = new JPanel(new GridLayout(1, 2, 8, 0));
        tables.setBackground(BG);
        tables.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

        tables.add(buildRegTable());
        tables.add(buildMemTable());
        add(tables, BorderLayout.CENTER);
    }

    private JPanel buildRegTable() {
        String[] cols = {"Register", "Number", "Value (hex)", "Value (dec)"};
        regModel = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        regTable = styledTable(regModel);
        regTable.getColumnModel().getColumn(0).setPreferredWidth(70);
        regTable.getColumnModel().getColumn(1).setPreferredWidth(50);
        regTable.getColumnModel().getColumn(2).setPreferredWidth(90);
        regTable.getColumnModel().getColumn(3).setPreferredWidth(80);

        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(PANEL_BG);
        p.setBorder(BorderFactory.createLineBorder(new Color(60,80,120)));
        JLabel title = makeLabel("  Registers", TITLE, Font.BOLD, 12);
        title.setBackground(HDR_BG); title.setOpaque(true);
        title.setBorder(BorderFactory.createEmptyBorder(4,4,4,0));
        p.add(title, BorderLayout.NORTH);
        p.add(new JScrollPane(regTable), BorderLayout.CENTER);
        return p;
    }

    private JPanel buildMemTable() {
        String[] cols = {"Address", "Data (hex)", "Data (dec)"};
        memModel = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        memTable = styledTable(memModel);
        memTable.getColumnModel().getColumn(0).setPreferredWidth(100);
        memTable.getColumnModel().getColumn(1).setPreferredWidth(90);
        memTable.getColumnModel().getColumn(2).setPreferredWidth(80);

        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(PANEL_BG);
        p.setBorder(BorderFactory.createLineBorder(new Color(60,80,120)));
        JLabel title = makeLabel("  Data Memory", TITLE, Font.BOLD, 12);
        title.setBackground(HDR_BG); title.setOpaque(true);
        title.setBorder(BorderFactory.createEmptyBorder(4,4,4,0));
        p.add(title, BorderLayout.NORTH);
        p.add(new JScrollPane(memTable), BorderLayout.CENTER);
        return p;
    }

    private JTable styledTable(DefaultTableModel model) {
        JTable t = new JTable(model) {
            @Override public Component prepareRenderer(TableCellRenderer r, int row, int col) {
                Component c = super.prepareRenderer(r, row, col);
                c.setBackground(row % 2 == 0 ? ROW_A : ROW_B);
                c.setForeground(col == 2 || col == 1 ? VAL : TEXT);
                return c;
            }
        };
        t.setBackground(ROW_A);
        t.setForeground(TEXT);
        t.setGridColor(new Color(40,55,80));
        t.setFont(new Font("Consolas", Font.PLAIN, 11));
        t.setRowHeight(18);
        t.setShowGrid(true);
        t.setIntercellSpacing(new Dimension(1,1));
        t.getTableHeader().setBackground(HDR_BG);
        t.getTableHeader().setForeground(HDR_FG);
        t.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 11));
        t.setSelectionBackground(new Color(60,90,150));
        t.setSelectionForeground(Color.WHITE);
        return t;
    }

    public void refresh() {
        refresh(null);
    }

    /**
     * Refresh UI; if displayStage is non-null, show that stage in the status
     * (useful to display the stage that was executed during the last cycle).
     */
    public void refresh(MIPSProcessor.Stage displayStage) {
        // ── Status ────────────────────────────────────────────────────
        stateLabel.setText("State: " + (displayStage != null ? displayStage.label() : cpu.currentStage.label()));
        cycleLabel.setText("Cycle: " + cpu.cycle);
        instrLabel.setText("Instruction: " + cpu.getInstructionString());

        // ── Registers ─────────────────────────────────────────────────
        regModel.setRowCount(0);
        String[] names = {"zero","at","v0","v1","a0","a1","a2","a3",
                "t0","t1","t2","t3","t4","t5","t6","t7",
                "s0","s1","s2","s3","s4","s5","s6","s7",
                "t8","t9","k0","k1","gp","sp","fp","ra"};

        // Show selected important registers + any non-zero ones
        Set<Integer> shown = new LinkedHashSet<>();
        shown.add(0); shown.add(8); shown.add(9); shown.add(10);
        shown.add(16); shown.add(17); shown.add(18);
        shown.add(28); shown.add(29); shown.add(30); shown.add(31);
        for (int i=0;i<32;i++) if (cpu.registers[i] != 0) shown.add(i);

        for (int i : shown) {
            int v = cpu.registers[i];
            regModel.addRow(new Object[]{
                "$"+names[i]+" ("+i+")",
                i,
                String.format("0x%08X", v),
                v
            });
        }

        // ── Data Memory ───────────────────────────────────────────────
        memModel.setRowCount(0);
        for (var e : cpu.dataMemory.entrySet()) {
            memModel.addRow(new Object[]{
                String.format("0x%08X", e.getKey()),
                String.format("0x%08X", e.getValue()),
                e.getValue()
            });
        }
    }

    public void setCPU(MIPSProcessor cpu) {
        this.cpu = cpu;
        refresh();
    }

    private JLabel makeLabel(String text, Color fg, int style, int size) {
        JLabel l = new JLabel(text);
        l.setForeground(fg);
        l.setFont(new Font("Segoe UI", style, size));
        l.setBackground(BG);
        return l;
    }

    private JSeparator makeSep() {
        JSeparator s = new JSeparator(JSeparator.VERTICAL);
        s.setForeground(new Color(60,80,120));
        s.setPreferredSize(new Dimension(1, 16));
        return s;
    }
}
