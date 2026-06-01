package visualizer;

import javax.swing.*;
import javax.swing.text.*;
import java.awt.*;

public class LogPanel extends JPanel {

    private JTextPane log;
    private StyledDocument doc;

    private static final Color BG     = new Color(14, 18, 28);
    private static final Color TEXT   = new Color(180, 200, 230);
    private static final Color FETCH  = new Color(100, 200, 255);
    private static final Color DECODE = new Color(180, 140, 255);
    private static final Color EXEC   = new Color(255, 200, 80);
    private static final Color MEM    = new Color(100, 220, 140);
    private static final Color WB     = new Color(255, 120, 120);
    private static final Color ERR    = new Color(255, 80, 80);
    private static final Color INFO   = new Color(140, 160, 200);

    public LogPanel() {
        setLayout(new BorderLayout());
        setBackground(BG);

        log = new JTextPane();
        log.setBackground(BG);
        log.setForeground(TEXT);
        log.setFont(new Font("Consolas", Font.PLAIN, 11));
        log.setEditable(false);
        doc = log.getStyledDocument();

        JScrollPane scroll = new JScrollPane(log);
        scroll.setBackground(BG);
        scroll.getViewport().setBackground(BG);
        scroll.setBorder(BorderFactory.createMatteBorder(1,0,0,0, new Color(50,70,110)));

        JLabel title = new JLabel("  Execution Log");
        title.setFont(new Font("Segoe UI", Font.BOLD, 12));
        title.setForeground(new Color(180,200,255));
        title.setBackground(new Color(25,32,50));
        title.setOpaque(true);
        title.setBorder(BorderFactory.createEmptyBorder(4,6,4,0));

        add(title,  BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);

        appendInfo("=== MIPS Multi-Cycle Processor Visualizer ===\n");
        appendInfo("Load a program or use the default, then use buttons to step through execution.\n\n");
    }

    public void appendCycleLog(int cycle, MIPSProcessor.Stage stage, String msg) {
        Color stageColor = switch (stage) {
            case FETCH         -> FETCH;
            case DECODE        -> DECODE;
            case EXECUTE       -> EXEC;
            case MEMORY_ACCESS -> MEM;
            case WRITE_BACK    -> WB;
        };
        append(String.format("[Cycle %3d] ", cycle), INFO);
        append(String.format("%-20s", stage.label()), stageColor);
        append(" " + msg + "\n", TEXT);
        scrollToBottom();
    }

    public void appendInfo(String msg) {
        append(msg, INFO);
        scrollToBottom();
    }

    public void appendError(String msg) {
        append("[ERROR] " + msg + "\n", ERR);
        scrollToBottom();
    }

    public void clear() {
        try { doc.remove(0, doc.getLength()); } catch (Exception ignored) {}
    }

    private void append(String text, Color color) {
        Style style = log.addStyle("s", null);
        StyleConstants.setForeground(style, color);
        try { doc.insertString(doc.getLength(), text, style); }
        catch (BadLocationException ignored) {}
    }

    private void scrollToBottom() {
        SwingUtilities.invokeLater(() ->
            log.setCaretPosition(doc.getLength()));
    }
}
