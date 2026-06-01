package visualizer;

import javax.swing.*;
import java.awt.*;
import java.util.List;

public class ProcessorVisualizerFrame extends JFrame {

    private MIPSProcessor cpu;
    private ControlPanel       controlPanel;
    private StateMachinePanel  stateMachinePanel;
    private DatapathPanel      datapathPanel;
    private RegisterMemoryPanel regMemPanel;
    private LogPanel           logPanel;

    private static final Color BG_DARK  = new Color(14, 18, 28);
    private static final Color BG_PANEL = new Color(20, 26, 40);
    private static final Color BORDER   = new Color(45, 60, 95);
    private static final Color HEADER   = new Color(25, 32, 50);

    public ProcessorVisualizerFrame() {
        cpu = new MIPSProcessor();
        setTitle("MIPS Multi-Cycle Processor State Machine Visualizer");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1400, 850);
        setMinimumSize(new Dimension(1100, 700));
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG_DARK);

        buildMenuBar();
        buildUI();
        regMemPanel.refresh();
    }

    private void buildMenuBar() {
        JMenuBar menuBar = new JMenuBar();
        menuBar.setBackground(new Color(18, 22, 34));
        menuBar.setBorder(BorderFactory.createMatteBorder(0,0,1,0, BORDER));

        JMenu fileMenu = darkMenu("File");
        JMenuItem miNew  = darkItem("New / Reset");
        JMenuItem miExit = darkItem("Exit");
        miNew.addActionListener(e -> reset());
        miExit.addActionListener(e -> System.exit(0));
        fileMenu.add(miNew); fileMenu.addSeparator(); fileMenu.add(miExit);

        JMenu runMenu = darkMenu("Run");
        JMenuItem miStep   = darkItem("Step Cycle      [F7]");
        JMenuItem miInstr  = darkItem("Step Instruction [F8]");
        JMenuItem miReset  = darkItem("Reset            [F5]");
        miStep.addActionListener(e -> stepCycle());
        miInstr.addActionListener(e -> stepInstruction());
        miReset.addActionListener(e -> reset());
        runMenu.add(miStep); runMenu.add(miInstr); runMenu.addSeparator(); runMenu.add(miReset);

        JMenu helpMenu = darkMenu("Help");
        JMenuItem miAbout = darkItem("About");
        miAbout.addActionListener(e -> showAbout());
        helpMenu.add(miAbout);

        menuBar.add(fileMenu);
        menuBar.add(runMenu);
        menuBar.add(helpMenu);
        setJMenuBar(menuBar);

        // Keyboard shortcuts
        getRootPane().registerKeyboardAction(e -> stepCycle(),
            KeyStroke.getKeyStroke("F7"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        getRootPane().registerKeyboardAction(e -> stepInstruction(),
            KeyStroke.getKeyStroke("F8"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        getRootPane().registerKeyboardAction(e -> reset(),
            KeyStroke.getKeyStroke("F5"), JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    private void buildUI() {
        // Create panels
        controlPanel      = new ControlPanel(this);
        stateMachinePanel = new StateMachinePanel(cpu);
        datapathPanel     = new DatapathPanel(cpu);
        regMemPanel       = new RegisterMemoryPanel(cpu);
        logPanel          = new LogPanel();

        // Create wrappers for scrollable sections
        JPanel controlWrapper      = wrapSection(controlPanel, "1. Control Panel");
        JPanel stateMachineWrapper = wrapSection(stateMachinePanel, "2. State Machine");
        JPanel datapathWrapper     = wrapSection(datapathPanel, "3. Multi-Cycle Datapath Visualizer");
        JPanel regMemWrapper       = wrapSection(regMemPanel, "4. Register & Memory View");
        JPanel logWrapper          = wrapSection(logPanel, "5. Execution Log");

        controlWrapper.setMinimumSize(new Dimension(220, 200));
        controlWrapper.setPreferredSize(new Dimension(260, 480));
        stateMachineWrapper.setMinimumSize(new Dimension(300, 200));
        stateMachineWrapper.setPreferredSize(new Dimension(380, 480));
        datapathWrapper.setMinimumSize(new Dimension(650, 200));
        datapathWrapper.setPreferredSize(new Dimension(760, 520));
        regMemWrapper.setMinimumSize(new Dimension(400, 220));
        logWrapper.setMinimumSize(new Dimension(300, 220));

        // Top row split: Control | State Machine | Datapath
        JSplitPane leftSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, controlWrapper, stateMachineWrapper);
        leftSplit.setResizeWeight(0.32);
        leftSplit.setDividerSize(5);
        leftSplit.setContinuousLayout(true);
        leftSplit.setBorder(null);
        leftSplit.setBackground(BG_DARK);

        JSplitPane topSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftSplit, datapathWrapper);
        topSplit.setResizeWeight(0.38);
        topSplit.setDividerSize(5);
        topSplit.setContinuousLayout(true);
        topSplit.setBorder(null);
        topSplit.setBackground(BG_DARK);

        // Bottom row split: Register/Memory | Log
        JSplitPane bottomSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, regMemWrapper, logWrapper);
        bottomSplit.setResizeWeight(0.65);
        bottomSplit.setDividerSize(5);
        bottomSplit.setContinuousLayout(true);
        bottomSplit.setBorder(null);
        bottomSplit.setBackground(BG_DARK);

        // Main vertical split: top row / bottom row
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, topSplit, bottomSplit);
        split.setResizeWeight(0.62);
        split.setDividerSize(5);
        split.setContinuousLayout(true);
        split.setBackground(BG_DARK);
        split.setBorder(null);
        split.setDividerLocation(520);

        add(split);
    }

    private JPanel wrapSection(JComponent component, String title) {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(BG_PANEL);
        wrapper.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER, 1),
            BorderFactory.createEmptyBorder(0,0,0,0)
        ));

        JLabel header = new JLabel("  " + title);
        header.setFont(new Font("Segoe UI", Font.BOLD, 12));
        header.setForeground(new Color(160, 185, 255));
        header.setBackground(HEADER);
        header.setOpaque(true);
        header.setBorder(BorderFactory.createEmptyBorder(4,4,4,4));
        header.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0,0,1,0, BORDER),
            BorderFactory.createEmptyBorder(4,6,4,4)
        ));

        JScrollPane scrollPane = new JScrollPane(component);
        scrollPane.setBackground(BG_PANEL);
        scrollPane.getViewport().setBackground(BG_PANEL);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);

        wrapper.add(header, BorderLayout.NORTH);
        wrapper.add(scrollPane, BorderLayout.CENTER);
        return wrapper;
    }

    // ── Public actions called by ControlPanel & menu ──────────────────
    public void stepCycle() {
        if (cpu.halted) {
            logPanel.appendInfo("CPU halted. Reset to run again.\n");
            return;
        }
        MIPSProcessor.Stage before = cpu.currentStage;
        String msg = cpu.stepCycle();
        logPanel.appendCycleLog(cpu.cycle, before, msg);
        refreshAll(before);
    }

    public void stepInstruction() {
        if (cpu.halted) {
            logPanel.appendInfo("CPU halted. Reset to run again.\n");
            return;
        }
        String msg = cpu.stepInstruction();
        for (String line : msg.split("\n")) {
            logPanel.appendCycleLog(cpu.cycle, cpu.currentStage, line);
        }
        refreshAll();
    }

    public void reset() {
        controlPanel.stopRun();
        cpu.reset();
        stateMachinePanel.setCPU(cpu);
        datapathPanel.setCPU(cpu);
        regMemPanel.setCPU(cpu);
        logPanel.clear();
        logPanel.appendInfo("=== CPU Reset ===\n");
        logPanel.appendInfo("Ready. Cycle 0. Stage: FETCH\n\n");
    }

    public void loadProgram(List<Integer> instructions) {
        cpu.loadProgram(instructions);
        stateMachinePanel.setCPU(cpu);
        datapathPanel.setCPU(cpu);
        regMemPanel.setCPU(cpu);
        logPanel.clear();
        logPanel.appendInfo(String.format("=== Program Loaded: %d instruction(s) ===\n", instructions.size()));
        for (int i=0; i<instructions.size(); i++) {
            logPanel.appendInfo(String.format("  [%02d] 0x%08X  %s\n", i,
                    instructions.get(i), cpu.disassemble(instructions.get(i))));
        }
        logPanel.appendInfo("\nReady to execute. Use Step Cycle or Start.\n\n");
    }

    public boolean isCPUHalted() { return cpu.halted; }

    private void refreshAll() { refreshAll(null); }

    private void refreshAll(MIPSProcessor.Stage displayStage) {
        stateMachinePanel.repaint();
        datapathPanel.repaint();
        regMemPanel.refresh(displayStage);
    }

    private void showAbout() {
        String msg = """
                MIPS Multi-Cycle Processor State Machine Visualizer
                ─────────────────────────────────────────────────────
                A cycle-accurate simulation of the MIPS multi-cycle
                datapath based on the Patterson & Hennessy design.

                States:
                  S0  FETCH          — IR ← Mem[PC]; PC ← PC+4
                  S1  DECODE         — A ← Reg[rs]; B ← Reg[rt]
                  S2  EXECUTE (ALU)  — ALUOut ← A op B
                  S3  MEM ACCESS (LOAD)  — MDR ← Mem[ALUOut]
                  S4  MEM ACCESS (STORE) — Mem[ALUOut] ← B
                  S5  WRITE BACK (ALU)   — Reg[rd] ← ALUOut
                  S5  WRITE BACK (LOAD)  — Reg[rt] ← MDR

                Keyboard shortcuts:
                  F5 — Reset
                  F7 — Step Cycle
                  F8 — Step Instruction

                Built with Java Swing.
                """;
        JOptionPane.showMessageDialog(this, msg, "About", JOptionPane.INFORMATION_MESSAGE);
    }

    // ── Dark-theme menu helpers ───────────────────────────────────────
    private JMenu darkMenu(String text) {
        JMenu m = new JMenu(text);
        m.setForeground(new Color(190,205,240));
        m.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        return m;
    }
    private JMenuItem darkItem(String text) {
        JMenuItem i = new JMenuItem(text);
        i.setBackground(new Color(22,28,44));
        i.setForeground(new Color(190,205,240));
        i.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        return i;
    }
}
