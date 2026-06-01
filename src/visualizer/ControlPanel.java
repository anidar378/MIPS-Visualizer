package visualizer;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.util.List;

public class ControlPanel extends JPanel {

    private JTextArea codeArea;
    private JButton btnLoad, btnStart, btnStepCycle, btnStepInstr, btnReset;
    private JSlider speedSlider;
    private JLabel  speedLabel;
    private Timer   autoTimer;
    private boolean running = false;

    private ProcessorVisualizerFrame parent;

    private static final Color BG       = new Color(22, 27, 42);
    private static final Color BTN_BG   = new Color(40, 55, 90);
    private static final Color BTN_FG   = new Color(200, 215, 240);
    private static final Color BTN_HOV  = new Color(60, 85, 140);
    private static final Color BTN_ACT  = new Color(255, 180, 50);
    private static final Color ACCENT   = new Color(80, 130, 255);
    private static final Color TEXT     = new Color(200, 215, 240);
    private static final Color CODE_BG  = new Color(16, 20, 32);
    private static final Color CODE_FG  = new Color(170, 220, 140);
    private static final Color TITLE    = new Color(180, 200, 255);
    private static final Color ERR      = new Color(255, 90, 90);

    public ControlPanel(ProcessorVisualizerFrame parent) {
        this.parent = parent;
        setPreferredSize(new Dimension(260, 0));
        setBackground(BG);
        setLayout(new BorderLayout(4, 4));
        setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        buildUI();
    }

    private void buildUI() {
        // Title
        JLabel title = new JLabel("1. Control Panel");
        title.setFont(new Font("Segoe UI", Font.BOLD, 13));
        title.setForeground(TITLE);
        title.setBorder(BorderFactory.createEmptyBorder(0,0,6,0));
        add(title, BorderLayout.NORTH);

        // Center: code editor
        JPanel codePanel = new JPanel(new BorderLayout(0,4));
        codePanel.setBackground(BG);
        JLabel codeTitle = new JLabel("MIPS Code:");
        codeTitle.setForeground(TEXT);
        codeTitle.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        codePanel.add(codeTitle, BorderLayout.NORTH);

        codeArea = new JTextArea(defaultCode());
        codeArea.setBackground(CODE_BG);
        codeArea.setForeground(CODE_FG);
        codeArea.setCaretColor(new Color(255,220,80));
        codeArea.setFont(new Font("Consolas", Font.PLAIN, 12));
        codeArea.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(60,80,120)),
            BorderFactory.createEmptyBorder(4,6,4,6)
        ));
        codeArea.setSelectionColor(new Color(60,90,150));
        codeArea.setSelectedTextColor(Color.WHITE);
        JScrollPane codeScroll = new JScrollPane(codeArea);
        codeScroll.setBackground(CODE_BG);
        codeScroll.getViewport().setBackground(CODE_BG);
        codeScroll.setBorder(BorderFactory.createEmptyBorder());
        codePanel.add(codeScroll, BorderLayout.CENTER);
        add(codePanel, BorderLayout.CENTER);

        // Bottom: buttons + speed
        JPanel bottom = new JPanel();
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        bottom.setBackground(BG);

        // Button row
        JPanel btnRow = new JPanel(new GridLayout(1, 5, 4, 0));
        btnRow.setBackground(BG);
        btnRow.setBorder(BorderFactory.createEmptyBorder(6,0,6,0));

        btnLoad      = makeBtn("Load Program",    ACCENT);
        btnStart     = makeBtn("▶ Start",         new Color(50,180,100));
        btnStepCycle = makeBtn("Step Cycle",      BTN_BG);
        btnStepInstr = makeBtn("Step Instruction",BTN_BG);
        btnReset     = makeBtn("⟳ Reset",         new Color(180,60,60));

        btnRow.add(btnLoad);
        btnRow.add(btnStart);
        btnRow.add(btnStepCycle);
        btnRow.add(btnStepInstr);
        btnRow.add(btnReset);
        bottom.add(btnRow);

        // Speed row
        JPanel speedRow = new JPanel(new BorderLayout(8,0));
        speedRow.setBackground(BG);
        JLabel lbl = new JLabel("Simulation Speed");
        lbl.setForeground(TEXT);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        speedSlider = new JSlider(1, 10, 5);
        speedSlider.setBackground(BG);
        speedSlider.setForeground(TEXT);
        speedSlider.setPaintTicks(false);
        speedSlider.setMajorTickSpacing(1);
        speedLabel  = new JLabel("500ms");
        speedLabel.setForeground(TEXT);
        speedLabel.setFont(new Font("Consolas", Font.PLAIN, 11));
        speedLabel.setPreferredSize(new Dimension(50,16));
        speedSlider.addChangeListener(e -> {
            int ms = sliderToMs(speedSlider.getValue());
            speedLabel.setText(ms + "ms");
            if (running && autoTimer != null) {
                autoTimer.setDelay(ms);
            }
        });
        speedRow.add(lbl,       BorderLayout.WEST);
        speedRow.add(speedSlider, BorderLayout.CENTER);
        speedRow.add(speedLabel,  BorderLayout.EAST);
        bottom.add(speedRow);

        add(bottom, BorderLayout.SOUTH);

        // ── Wire button actions ───────────────────────────────────────
        btnLoad.addActionListener(e -> loadProgram());
        btnStart.addActionListener(e -> toggleRun());
        btnStepCycle.addActionListener(e -> { stopRun(); parent.stepCycle(); });
        btnStepInstr.addActionListener(e -> { stopRun(); parent.stepInstruction(); });
        btnReset.addActionListener(e -> { stopRun(); parent.reset(); });
    }

    // ── Actions ───────────────────────────────────────────────────────
    private void loadProgram() {
        stopRun();
        try {
            List<Integer> instrs = MIPSProcessor.assemble(codeArea.getText());
            if (instrs.isEmpty()) {
                JOptionPane.showMessageDialog(this, "No instructions assembled.",
                        "Empty Program", JOptionPane.WARNING_MESSAGE);
                return;
            }
            parent.loadProgram(instrs);
            codeArea.setForeground(CODE_FG);
        } catch (Exception ex) {
            codeArea.setForeground(ERR);
            JOptionPane.showMessageDialog(this,
                    "Assembler error:\n" + ex.getMessage(),
                    "Parse Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void toggleRun() {
        if (running) {
            stopRun();
        } else {
            startRun();
        }
    }

    private void startRun() {
        running = true;
        btnStart.setText("⏸ Pause");
        btnStart.setBackground(new Color(200,140,30));
        int delay = sliderToMs(speedSlider.getValue());
        autoTimer = new Timer(delay, e -> {
            if (parent.isCPUHalted()) {
                stopRun();
                return;
            }
            parent.stepCycle();
        });
        autoTimer.start();
    }

    public void stopRun() {
        running = false;
        if (autoTimer != null) autoTimer.stop();
        btnStart.setText("▶ Start");
        btnStart.setBackground(new Color(50,180,100));
    }

    private int sliderToMs(int v) {
        // 1 → 1000ms, 10 → 50ms
        return (int)(1050 - v * 100);
    }

    private JButton makeBtn(String text, Color bg) {
        JButton b = new JButton(text);
        b.setBackground(bg);
        b.setForeground(BTN_FG);
        b.setFont(new Font("Segoe UI", Font.BOLD, 11));
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(bg.brighter(), 1),
            BorderFactory.createEmptyBorder(5,8,5,8)
        ));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { b.setBackground(bg.brighter()); }
            public void mouseExited (MouseEvent e) { b.setBackground(bg); }
        });
        return b;
    }

    private String defaultCode() {
        return "# MIPS Multi-Cycle Demo Program\n" +
               "# Registers: $s0=base addr of array\n" +
               "#\n" +
               "LW  $t0, 0($s0)\n" +
               "LW  $t1, 0($s1)\n" +
               "ADD $t2, $t0, $t1\n" +
               "SW  $t2, 0($s2)\n" +
               "BEQ $t0, $t1, end\n" +
               "LW  $t3, 4($s0)\n" +
               "SUB $t4, $t2, $t3\n" +
               "end:\n" +
               "ADD $t5, $zero, $zero\n";
    }
}
