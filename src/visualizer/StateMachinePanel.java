package visualizer;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;

public class StateMachinePanel extends JPanel {

    private MIPSProcessor cpu;

    // Panel dimensions
    private static final int W = 460, H = 540;

    // Box dimensions
    private static final int BW = 120, BH1 = 32, BH2 = 44, ARC = 8;

    // Column centre-x
    private static final int CX_L = 90;
    private static final int CX_M = 230;
    private static final int CX_R = 370;

    // Row centre-y
    private static final int RY_FETCH   =  52;
    private static final int RY_DECODE  = 112;
    private static final int RY_EXEC    = 172;
    private static final int RY_MEM     = 248;
    private static final int RY_WB      = 330;
    // Branch shares RY_MEM row (mid col); Jump shares RY_WB row (mid col)

    // Five separate loopback spine x-values — one per returning state
    // Left spines (states on left/mid)
    private static final int SP_LOAD_WB = 10;   // teal,  Load WB
    private static final int SP_BRANCH  = 22;   // amber, Branch
    private static final int SP_JUMP    = 34;   // amber, Jump
    // Right spines (states on right)
    private static final int SP_STORE   = 450;  // coral, Mem Store
    private static final int SP_ALU     = 438;  // coral, WB ALU

    // Bottom rail y — each spine uses a slightly different y to stay separated
    private static final int RAIL_LOAD  = 430;
    private static final int RAIL_BR    = 440;
    private static final int RAIL_JUMP  = 450;
    private static final int RAIL_STORE = 440;
    private static final int RAIL_ALU   = 450;

    // Colours
    private static final Color C_PURPLE = new Color(127, 119, 221);
    private static final Color C_TEAL   = new Color( 29, 158, 117);
    private static final Color C_CORAL  = new Color(216,  90,  48);
    private static final Color C_AMBER  = new Color(186, 117,  23);
    private static final Color C_BG     = new Color( 22,  25,  34);
    private static final Color C_ACTIVE = new Color(255, 220,  50);
    private static final Color C_TEXT   = new Color(210, 218, 235);
    private static final Color C_SUB    = new Color(160, 175, 200);
    private static final Color C_LEGEND = new Color( 32,  37,  50);

    private static final Font F_TITLE = new Font("Consolas", Font.BOLD,  10);
    private static final Font F_SUB   = new Font("Consolas", Font.PLAIN,  9);

    // Node table: { cx, cy, boxH, nodeId }
    private static final int[][] NODES = {
        { CX_M, RY_FETCH,  BH1, 0 },
        { CX_M, RY_DECODE, BH1, 1 },
        { CX_M, RY_EXEC,   BH1, 2 },
        { CX_L, RY_MEM,    BH2, 3 },  // Mem (Load)
        { CX_M, RY_MEM,    BH2, 7 },  // Branch  — shares MEM row
        { CX_R, RY_MEM,    BH2, 4 },  // Mem (Store)
        { CX_L, RY_WB,     BH2, 6 },  // WB (Load)
        { CX_M, RY_WB,     BH2, 8 },  // Jump    — shares WB row
        { CX_R, RY_WB,     BH2, 5 },  // WB (ALU)
    };

    private static final String[] TITLES = {
        "S0: Fetch", "S1: Decode", "S2: Execute",
        "S3: Mem (Load)", "S6: Branch",  "S4: Mem (Store)",
        "S5: WB (Load)",  "S7: Jump",    "S5: WB (ALU)"
    };
    private static final String[] SUBS = {
        null, null, null,
        null, "PC \u2190 target", null,
        null, "PC \u2190 addr",   null
    };
    private static final Color[] COLORS = {
        C_PURPLE, C_PURPLE, C_PURPLE,
        C_TEAL,   C_AMBER,  C_CORAL,
        C_TEAL,   C_AMBER,  C_CORAL
    };

    public StateMachinePanel(MIPSProcessor cpu) {
        this.cpu = cpu;
        setBackground(C_BG);
        setPreferredSize(new Dimension(W, H));
    }

    public void setCPU(MIPSProcessor cpu) { this.cpu = cpu; repaint(); }

    private int activeNode() {
        if (cpu == null) return -1;
        return switch (cpu.currentStage) {
            case FETCH         -> 0;
            case DECODE        -> 1;
            case EXECUTE       -> 2;
            case MEMORY_ACCESS -> cpu.instrType == MIPSProcessor.InstrType.LOAD ? 3 : 4;
            case WRITE_BACK    -> switch (cpu.instrType) {
                case R_TYPE -> 5;
                case LOAD   -> 6;
                default     -> 7;
            };
        };
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,      RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        drawArrows(g2);
        drawNodes(g2);
        drawLegend(g2);
    }

    // ── Nodes ────────────────────────────────────────────────────────────────

    private void drawNodes(Graphics2D g2) {
        int active = activeNode();
        for (int i = 0; i < NODES.length; i++) {
            int cx = NODES[i][0], cy = NODES[i][1], bh = NODES[i][2];
            boolean isActive = (NODES[i][3] == active);
            int x = cx - BW / 2, y = cy - bh / 2;

            g2.setColor(new Color(0, 0, 0, 60));
            g2.fillRoundRect(x + 2, y + 2, BW, bh, ARC, ARC);

            g2.setColor(isActive ? C_ACTIVE : blend(COLORS[i], C_BG, 0.38f));
            g2.fillRoundRect(x, y, BW, bh, ARC, ARC);

            g2.setStroke(new BasicStroke(isActive ? 1.8f : 0.8f));
            g2.setColor(isActive ? C_ACTIVE : COLORS[i]);
            g2.drawRoundRect(x, y, BW, bh, ARC, ARC);

            Color tc = isActive ? new Color(20, 20, 20) : C_TEXT;
            String sub = SUBS[i];
            if (sub == null) {
                g2.setFont(F_TITLE); g2.setColor(tc);
                drawCentred(g2, TITLES[i], cx, cy);
            } else {
                g2.setFont(F_TITLE); g2.setColor(tc);
                drawCentred(g2, TITLES[i], cx, cy - 7);
                g2.setFont(F_SUB);
                g2.setColor(isActive ? new Color(40, 40, 40) : C_SUB);
                drawCentred(g2, sub, cx, cy + 7);
            }
        }
    }

    // ── Arrows ───────────────────────────────────────────────────────────────

    private void drawArrows(Graphics2D g2) {
        Stroke solid = new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
        Stroke dash  = new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                                        8f, new float[]{4f, 3f}, 0f);

        // ── Forward ──────────────────────────────────────────────────────

        // Fetch → Decode → Execute (straight down)
        arr(g2, solid, C_PURPLE, CX_M, RY_FETCH + BH1/2, CX_M, RY_DECODE - BH1/2);
        arr(g2, solid, C_PURPLE, CX_M, RY_DECODE + BH1/2, CX_M, RY_EXEC - BH1/2);

        // Execute → Mem(Load): exit left, go to left col
        poly(g2, solid, C_TEAL, true,
            CX_M - BW/2, RY_EXEC,
            CX_L,        RY_EXEC,
            CX_L,        RY_MEM - BH2/2);

        // Execute → Mem(Store): exit right, go to right col
        poly(g2, solid, C_CORAL, true,
            CX_M + BW/2, RY_EXEC,
            CX_R,        RY_EXEC,
            CX_R,        RY_MEM - BH2/2);

        // Execute → WB(ALU): far-right detour (avoids Store box), dashed
        poly(g2, dash, C_CORAL, true,
            CX_M + BW/2,   RY_EXEC,
            CX_R + BW/2 + 18, RY_EXEC,
            CX_R + BW/2 + 18, RY_WB,
            CX_R + BW/2,   RY_WB);

        // Execute → Branch: straight down mid col
        arr(g2, solid, C_AMBER, CX_M, RY_EXEC + BH1/2, CX_M, RY_MEM - BH2/2);

        // Execute → Jump: step right of Branch box, dashed
        poly(g2, dash, C_AMBER, true,
            CX_M + BW/2,      RY_EXEC + 8,
            CX_M + BW/2 + 16, RY_EXEC + 8,
            CX_M + BW/2 + 16, RY_WB,
            CX_M + BW/2,      RY_WB);

        // Mem(Load) → WB(Load)
        arr(g2, solid, C_TEAL, CX_L, RY_MEM + BH2/2, CX_L, RY_WB - BH2/2);

        // ── Loopbacks — every path on its own spine + rail ────────────────

        // WB(Load) → Fetch   [spine=10, rail=430]
        loopback(g2, dash, C_TEAL,
            CX_L - BW/2, RY_WB,       SP_LOAD_WB, RAIL_LOAD,
            CX_M - BW/2, RY_FETCH);

        // Branch → Fetch     [spine=22, rail=440]
        loopback(g2, dash, C_AMBER,
            CX_M - BW/2, RY_MEM,      SP_BRANCH,  RAIL_BR,
            CX_M - BW/2, RY_FETCH);

        // Jump → Fetch       [spine=34, rail=450]
        loopback(g2, dash, C_AMBER,
            CX_M - BW/2, RY_WB,       SP_JUMP,    RAIL_JUMP,
            CX_M - BW/2, RY_FETCH);

        // Mem(Store) → Fetch [spine=450, rail=440]
        loopback(g2, dash, C_CORAL,
            CX_R + BW/2, RY_MEM,      SP_STORE,   RAIL_STORE,
            CX_M + BW/2, RY_FETCH);

        // WB(ALU) → Fetch    [spine=438, rail=450]
        loopback(g2, dash, C_CORAL,
            CX_R + BW/2, RY_WB,       SP_ALU,     RAIL_ALU,
            CX_M + BW/2, RY_FETCH);
    }

    // ── Arrow drawing helpers ─────────────────────────────────────────────────

    private void arr(Graphics2D g2, Stroke s, Color c, int x1, int y1, int x2, int y2) {
        g2.setStroke(s); g2.setColor(c);
        g2.drawLine(x1, y1, x2, y2);
        head(g2, c, x1, y1, x2, y2);
    }

    private void poly(Graphics2D g2, Stroke s, Color c, boolean arrowEnd, int... pts) {
        g2.setStroke(s); g2.setColor(c);
        Path2D.Float p = new Path2D.Float();
        p.moveTo(pts[0], pts[1]);
        for (int i = 2; i < pts.length; i += 2) p.lineTo(pts[i], pts[i + 1]);
        g2.draw(p);
        if (arrowEnd) {
            int n = pts.length;
            head(g2, c, pts[n - 4], pts[n - 3], pts[n - 2], pts[n - 1]);
        }
    }

    /**
     * Loopback route:
     *   (fromX,fromY) → spineX → railY → toX → (toX,toY)
     *
     * Each loopback has a unique spineX and railY so no two share
     * the same horizontal or vertical segment.
     */
    private void loopback(Graphics2D g2, Stroke s, Color c,
                           int fromX, int fromY,
                           int spineX, int railY,
                           int toX, int toY) {
        poly(g2, s, c, true,
            fromX,  fromY,
            spineX, fromY,
            spineX, railY,
            toX,    railY,
            toX,    toY);
    }

    private void head(Graphics2D g2, Color c, int x1, int y1, int x2, int y2) {
        double a = Math.atan2(y2 - y1, x2 - x1);
        int sz = 6;
        int[] xp = { x2, x2 - (int)(sz * Math.cos(a - 0.42)), x2 - (int)(sz * Math.cos(a + 0.42)) };
        int[] yp = { y2, y2 - (int)(sz * Math.sin(a - 0.42)), y2 - (int)(sz * Math.sin(a + 0.42)) };
        g2.setColor(c);
        g2.fillPolygon(xp, yp, 3);
    }

    // ── Legend ────────────────────────────────────────────────────────────────

    private void drawLegend(Graphics2D g2) {
        int lx = 6, ly = H - 68, lw = W - 12, lh = 60;
        g2.setColor(C_LEGEND);
        g2.fillRoundRect(lx, ly, lw, lh, 8, 8);
        g2.setColor(new Color(255, 255, 255, 22));
        g2.setStroke(new BasicStroke(0.6f));
        g2.drawRoundRect(lx, ly, lw, lh, 8, 8);

        g2.setFont(F_SUB);
        int r1 = ly + 18, r2 = ly + 40;

        swatch(g2, C_PURPLE, "Always",    lx + 8,   r1);
        swatch(g2, C_TEAL,   "Load",      lx + 90,  r1);
        swatch(g2, C_CORAL,  "Store/ALU", lx + 158, r1);
        swatch(g2, C_AMBER,  "Br / Jump", lx + 260, r1);

        // stroke samples row 2
        g2.setColor(C_SUB);
        g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawLine(lx + 8, r2, lx + 26, r2);
        head(g2, C_SUB, lx + 8, r2, lx + 26, r2);
        g2.drawString("forward", lx + 30, r2 + 4);

        g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                                     8f, new float[]{4f, 3f}, 0f));
        g2.drawLine(lx + 115, r2, lx + 133, r2);
        head(g2, C_SUB, lx + 115, r2, lx + 133, r2);
        g2.drawString("skip / return to Fetch", lx + 137, r2 + 4);
    }

    private void swatch(Graphics2D g2, Color c, String label, int x, int y) {
        g2.setColor(c);
        g2.fillRoundRect(x, y - 6, 10, 10, 3, 3);
        g2.setColor(C_SUB);
        g2.setFont(F_SUB);
        g2.drawString(label, x + 14, y + 3);
    }

    // ── Utilities ─────────────────────────────────────────────────────────────

    private void drawCentred(Graphics2D g2, String text, int cx, int cy) {
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(text, cx - fm.stringWidth(text) / 2, cy + fm.getAscent() / 2 - 1);
    }

    private Color blend(Color a, Color b, float r) {
        return new Color(
            (int)(a.getRed()   * r + b.getRed()   * (1 - r)),
            (int)(a.getGreen() * r + b.getGreen() * (1 - r)),
            (int)(a.getBlue()  * r + b.getBlue()  * (1 - r)));
    }
}


// LW   $t0, 0($s0)
//         LW   $t1, 4($s0)
//         ADD  $t2, $t0, $t1
//         SW   $t2, 0($s2)
//         BEQ  $t0, $t1, equal
//         SUB  $t3, $t2, $t0
//         SW   $t3, 4($s2)
//         J    done
// equal:
//         ADD  $t3, $t2, $t2
//         SW   $t3, 4($s2)
//         BEQ  $t3, $zero, zero_check
//         J    done
// zero_check:
//         ADD  $t4, $zero, $zero
// done:
//         LW   $t5, 8($s0)
//         ADD  $t6, $t5, $t2
//         SW   $t6, 8($s2)