package visualizer;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Multi-Cycle MIPS Datapath Visualizer
 *
 * Layout (all coordinates in a 900 x 560 panel):
 *
 *   Col:   0        1         2          3           4           5
 *   X:    30       140       290        430          580         720
 *
 *   Row 0  (y=40)  ─ title bar
 *   Row 1  (y=80)  ─ PC  ──► InstrMem ──► IR  ──► RegFile ──► ALU ──► DataMem
 *   Row 2  (y=200) ─ (wire lanes / mux labels)
 *   Row 3  (y=260) ─                       MDR         A/B latches   ALUOut
 *   Row 4  (y=380) ─ control signals panel
 *
 * Wires are routed via explicit elbow paths so they never pass
 * through the interior of any component rectangle.
 */
public class DatapathPanel extends JPanel {

    private MIPSProcessor cpu;

    // ── Palette ───────────────────────────────────────────────────────
    private static final Color BG         = new Color(13, 17, 27);
    private static final Color WIRE_OFF   = new Color(50, 68, 95);
    private static final Color WIRE_ON    = new Color(255, 85, 85);
    private static final Color WIRE_DATA  = new Color(70, 190, 255);
    private static final Color WIRE_WB    = new Color(120, 255, 160);
    private static final Color BOX_FILL   = new Color(28, 38, 60);
    private static final Color BOX_DARK   = new Color(20, 28, 46);
    private static final Color BOX_BORD   = new Color(70, 100, 160);
    private static final Color ACTIVE_BG  = new Color(255, 215, 50, 35);
    private static final Color ACTIVE_BD  = new Color(255, 215, 50);
    private static final Color TEXT_PRI   = new Color(210, 220, 245);
    private static final Color TEXT_SEC   = new Color(120, 148, 195);
    private static final Color TEXT_VAL   = new Color(90, 225, 125);
    private static final Color CTRL_PANEL = new Color(16, 22, 36);

    // ── Component rectangles [x, y, w, h] ────────────────────────────
    //  Row 1  (top datapath row)
    private static final int[] PC_BOX      = { 30,  80,  55,  46};
    private static final int[] IMEM_BOX    = {120,  60, 100, 100};   // Instruction Memory
    private static final int[] IR_BOX      = {270,  80, 110,  46};
    private static final int[] REGF_BOX    = {420,  55, 110, 130};
    private static final int[] ALU_BOX     = {575, 65,  80, 110};    // drawn as trapezoid
    private static final int[] DMEM_BOX    = {700,  60, 110, 120};   // Data Memory

    //  Row 2  (intermediate latches)
    private static final int[] MDR_BOX     = {270, 230, 110,  38};
    private static final int[] A_LATCH     = {420, 215,  90,  36};
    private static final int[] B_LATCH     = {420, 260,  90,  36};
    private static final int[] ALUOUT_BOX  = {575, 215,  95,  38};

    // Wire routing lanes (horizontal y-values between component rows)
    private static final int LANE_TOP    = 50;   // above IMEM – PC feedback
    private static final int LANE_MID    = 200;  // between row1 and latches
    private static final int LANE_BOT    = 310;  // below latches – WB path

    public DatapathPanel(MIPSProcessor cpu) {
        this.cpu = cpu;
        setBackground(BG);
        setPreferredSize(new Dimension(900, 560));
    }

    public void setCPU(MIPSProcessor cpu) { this.cpu = cpu; repaint(); }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,      RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,    RenderingHints.VALUE_STROKE_PURE);

        drawWires(g2);        // draw wires first so boxes appear on top
        drawComponents(g2);
        drawControlSignals(g2);
        drawTitle(g2);
    }

    // ─── Components ──────────────────────────────────────────────────

    private void drawComponents(Graphics2D g2) {
        boolean fetch   = cpu.currentStage == MIPSProcessor.Stage.FETCH;
        boolean decode  = cpu.currentStage == MIPSProcessor.Stage.DECODE;
        boolean execute = cpu.currentStage == MIPSProcessor.Stage.EXECUTE;
        boolean memAcc  = cpu.currentStage == MIPSProcessor.Stage.MEMORY_ACCESS;
        boolean wb      = cpu.currentStage == MIPSProcessor.Stage.WRITE_BACK;

        // PC
        drawBox(g2, PC_BOX, "PC",
                String.format("0x%06X", cpu.PC), fetch, false);

        // Instruction Memory
        drawNamedBox(g2, IMEM_BOX, "Instruction\nMemory",
                new String[]{"Addr", "Data"},
                fetch, true);

        // IR
        drawBox(g2, IR_BOX, "IR",
                String.format("0x%08X", cpu.IR),
                fetch || decode, false);

        // Register File
        drawRegFile(g2, decode || wb);

        // ALU  (trapezoid)
        drawALU(g2, execute);

        // Data Memory
        drawDataMem(g2, memAcc);

        // MDR
        drawBox(g2, MDR_BOX, "MDR",
                String.format("%d", cpu.MDR),
                memAcc && cpu.instrType == MIPSProcessor.InstrType.LOAD, false);

        // A, B latches
        drawBox(g2, A_LATCH, "A",
                String.format("0x%08X", cpu.A),
                decode || execute, true);
        drawBox(g2, B_LATCH, "B",
                String.format("0x%08X", cpu.B),
                decode || execute, true);

        // ALUOut
        drawBox(g2, ALUOUT_BOX, "ALUOut",
                execute ? Long.toString(cpu.ALUOut) : "—",
                execute, false);
    }

    private void drawBox(Graphics2D g2, int[] b, String label, String val,
                         boolean active, boolean small) {
        int x=b[0], y=b[1], w=b[2], h=b[3];
        // glow
        if (active) {
            g2.setColor(ACTIVE_BG);
            g2.fillRoundRect(x-3, y-3, w+6, h+6, 12, 12);
        }
        g2.setColor(active ? new Color(35, 50, 80) : BOX_FILL);
        g2.fillRoundRect(x, y, w, h, 8, 8);
        g2.setColor(active ? ACTIVE_BD : BOX_BORD);
        g2.setStroke(new BasicStroke(active ? 1.8f : 1f));
        g2.drawRoundRect(x, y, w, h, 8, 8);

        g2.setFont(new Font("Consolas", Font.BOLD, small ? 9 : 10));
        g2.setColor(TEXT_SEC);
        g2.drawString(label, x+5, y+13);
        g2.setFont(new Font("Consolas", Font.PLAIN, small ? 8 : 9));
        g2.setColor(TEXT_VAL);
        // wrap long value
        if (val.length() > 13 && w < 100) {
            g2.drawString(val.substring(0,10)+"…", x+5, y+h-5);
        } else {
            g2.drawString(val, x+5, y+h-5);
        }
    }

    private void drawNamedBox(Graphics2D g2, int[] b, String title,
                              String[] ports, boolean active, boolean splitTitle) {
        int x=b[0], y=b[1], w=b[2], h=b[3];
        if (active) {
            g2.setColor(ACTIVE_BG);
            g2.fillRoundRect(x-3, y-3, w+6, h+6, 12, 12);
        }
        g2.setColor(active ? new Color(35, 50, 80) : BOX_DARK);
        g2.fillRoundRect(x, y, w, h, 10, 10);
        g2.setColor(active ? ACTIVE_BD : BOX_BORD);
        g2.setStroke(new BasicStroke(active ? 2f : 1f));
        g2.drawRoundRect(x, y, w, h, 10, 10);

        g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
        g2.setColor(TEXT_PRI);
        if (splitTitle) {
            String[] lines = title.split("\n");
            int ty = y + 16;
            for (String l : lines) { centreString(g2, l, x+w/2, ty); ty+=14; }
        } else {
            centreString(g2, title, x+w/2, y+18);
        }
        g2.setFont(new Font("Consolas", Font.PLAIN, 9));
        g2.setColor(TEXT_SEC);
        int py = y + (splitTitle ? 52 : 38);
        for (String p : ports) {
            centreString(g2, p, x+w/2, py); py += 14;
        }
    }

    private void drawRegFile(Graphics2D g2, boolean active) {
        int[] b = REGF_BOX;
        int x=b[0], y=b[1], w=b[2], h=b[3];
        if (active) { g2.setColor(ACTIVE_BG); g2.fillRoundRect(x-3,y-3,w+6,h+6,12,12); }
        g2.setColor(active ? new Color(35,50,80) : BOX_DARK);
        g2.fillRoundRect(x,y,w,h,10,10);
        g2.setColor(active ? ACTIVE_BD : BOX_BORD);
        g2.setStroke(new BasicStroke(active?2f:1f));
        g2.drawRoundRect(x,y,w,h,10,10);
        g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
        g2.setColor(TEXT_PRI);
        centreString(g2,"Registers",x+w/2,y+15);
        g2.setFont(new Font("Consolas",Font.PLAIN,9));
        g2.setColor(TEXT_VAL);
        g2.drawString(String.format("rs=%s=%d", MIPSProcessor.regName(cpu.rs), cpu.A), x+5, y+35);
        g2.drawString(String.format("rt=%s=%d", MIPSProcessor.regName(cpu.rt), cpu.B), x+5, y+50);
        g2.setColor(TEXT_SEC);
        g2.drawString("RegDst="+b2i(cpu.RegDst),  x+5, y+70);
        g2.drawString("RegWr=" +b2i(cpu.RegWrite), x+5, y+83);
        g2.drawString("MemReg="+b2i(cpu.MemtoReg), x+5, y+96);
    }

    private void drawALU(Graphics2D g2, boolean active) {
        int[] b = ALU_BOX;
        int x=b[0], y=b[1], w=b[2], h=b[3];
        int notch = 14;
        int[] xp = {x,    x+w,    x+w-notch, x+notch};
        int[] yp = {y,    y,      y+h,        y+h    };
        Polygon alu = new Polygon(xp, yp, 4);
        if (active) {
            g2.setColor(ACTIVE_BG);
            g2.fillPolygon(xp, yp, 4);
        }
        g2.setColor(active ? new Color(50,75,120) : new Color(28,42,70));
        g2.fillPolygon(alu);
        g2.setColor(active ? ACTIVE_BD : BOX_BORD);
        g2.setStroke(new BasicStroke(active?2f:1f));
        g2.drawPolygon(alu);
        g2.setFont(new Font("Segoe UI",Font.BOLD,12));
        g2.setColor(TEXT_PRI);
        centreString(g2,"ALU",x+w/2,y+h/2-4);
        g2.setFont(new Font("Consolas",Font.PLAIN,9));
        g2.setColor(TEXT_VAL);
        centreString(g2, active ? Long.toString(cpu.ALUOut) : "—", x+w/2, y+h/2+12);
        g2.setColor(TEXT_SEC);
        centreString(g2,"Op="+cpu.ALUOp, x+w/2, y+h/2+24);
    }

    private void drawDataMem(Graphics2D g2, boolean active) {
        int[] b = DMEM_BOX;
        int x=b[0], y=b[1], w=b[2], h=b[3];
        if (active) { g2.setColor(ACTIVE_BG); g2.fillRoundRect(x-3,y-3,w+6,h+6,12,12); }
        g2.setColor(active ? new Color(35,50,80) : BOX_DARK);
        g2.fillRoundRect(x,y,w,h,10,10);
        g2.setColor(active ? ACTIVE_BD : BOX_BORD);
        g2.setStroke(new BasicStroke(active?2f:1f));
        g2.drawRoundRect(x,y,w,h,10,10);
        g2.setFont(new Font("Segoe UI",Font.BOLD,11));
        g2.setColor(TEXT_PRI);
        centreString(g2,"Data Memory",x+w/2,y+16);
        g2.setFont(new Font("Consolas",Font.PLAIN,8));
        int py = y+30; int count=0;
        for (var e : cpu.dataMemory.entrySet()) {
            if (count++>=5) break;
            g2.setColor(TEXT_VAL);
            centreString(g2, String.format("0x%X:%d",e.getKey(),e.getValue()), x+w/2, py);
            py+=13;
        }
        g2.setColor(TEXT_SEC);
        centreString(g2, "MRd="+b2i(cpu.MemRead)+"  MWr="+b2i(cpu.MemWrite), x+w/2, y+h-6);
    }

    // ─── Wires ───────────────────────────────────────────────────────
    /**
     * All wires are drawn as orthogonal (Manhattan-style) elbow paths.
     * Every segment is a horizontal or vertical line, so they travel
     * along routing lanes between component rows and never clip through
     * any box.
     *
     * Routing convention:
     *   wire exits a box from its right-centre, enters from its left-centre
     *   (or top/bottom when going up/down).
     *   Elbows are routed via intermediate horizontal lanes.
     */
    private void drawWires(Graphics2D g2) {
        boolean fetch   = cpu.currentStage == MIPSProcessor.Stage.FETCH;
        boolean decode  = cpu.currentStage == MIPSProcessor.Stage.DECODE;
        boolean execute = cpu.currentStage == MIPSProcessor.Stage.EXECUTE;
        boolean memAcc  = cpu.currentStage == MIPSProcessor.Stage.MEMORY_ACCESS;
        boolean wb      = cpu.currentStage == MIPSProcessor.Stage.WRITE_BACK;

        // ── 1. PC → Instruction Memory (top edge of IMEM row) ──────
        // PC right-centre → IMEM left-centre
        hElbow(g2,
               rx(PC_BOX), cy(PC_BOX),
               lx(IMEM_BOX), cy(IMEM_BOX),
               fetch, WIRE_DATA);

        // ── 2. Instruction Memory → IR ──────────────────────────────
        hElbow(g2,
               rx(IMEM_BOX), cy(IMEM_BOX),
               lx(IR_BOX),   cy(IR_BOX),
               fetch, WIRE_DATA);

        // ── 3. IR → Register File (decode) ─────────────────────────
        // route via LANE_MID so it doesn't clip through boxes:
        //  IR bottom → down to LANE_MID → right to RegFile left-mid
        int irBot = by(IR_BOX); int irMidX = cx(IR_BOX);
        int rfLx  = lx(REGF_BOX); int rfMidY = cy(REGF_BOX);
        if (decode) {
            vElbowDown(g2, irMidX, irBot, rfLx, rfMidY, LANE_MID+10, decode, WIRE_DATA);
        } else {
            vElbowDown(g2, irMidX, irBot, rfLx, rfMidY, LANE_MID+10, false, WIRE_OFF);
        }

        // ── 4. Register File A → ALU top-left input ─────────────────
        // RegFile right at y ≈ top-quarter → ALU left at top
        int rfAy = REGF_BOX[1] + 35;
        hElbow(g2,
               rx(REGF_BOX), rfAy,
               lx(ALU_BOX),  ALU_BOX[1]+22,
               decode||execute, WIRE_DATA);

        // ── 5. Register File B → ALU bottom-left input ──────────────
        int rfBy = REGF_BOX[1] + 85;
        hElbow(g2,
               rx(REGF_BOX), rfBy,
               lx(ALU_BOX),  ALU_BOX[1]+ALU_BOX[3]-22,
               decode||execute, WIRE_DATA);

        // ── 6. ALU → ALUOut ─────────────────────────────────────────
        // ALU right-centre → ALUOut left-centre
        // ALU right edge is at x+w-notch for the trapezoid; approximate as rx(ALU_BOX)-14
        int aluRx = rx(ALU_BOX) - 14;
        int aluCy = cy(ALU_BOX);
        // go right then down to ALUOut
        int aluOutLx = lx(ALUOUT_BOX); int aluOutCy = cy(ALUOUT_BOX);
        // elbow: right from ALU → down → right to ALUOut
        elbow(g2, aluRx, aluCy, aluOutLx, aluOutCy, execute, WIRE_ON);

        // ── 7. ALUOut → Data Memory address port ────────────────────
        hElbow(g2,
               rx(ALUOUT_BOX), cy(ALUOUT_BOX),
               lx(DMEM_BOX),   cy(DMEM_BOX),
               memAcc, WIRE_ON);

        // ── 8. Memory → MDR (load) ──────────────────────────────────
        // DMEM right → bend down → left to MDR right
        int dmemRx = rx(DMEM_BOX); int dmemCy = cy(DMEM_BOX)+30;
        int mdrRx  = rx(MDR_BOX);  int mdrCy  = cy(MDR_BOX);
        boolean loadActive = memAcc && cpu.instrType == MIPSProcessor.InstrType.LOAD;
        // Route: dmemRx,dmemCy → right stub → down to mdrCy lane → left to mdrRx
        int stubX = dmemRx + 16;
        polyWire(g2, loadActive, WIRE_DATA,
                 dmemRx, dmemCy,
                 stubX,  dmemCy,
                 stubX,  mdrCy,
                 mdrRx,  mdrCy);

        // ── 9. MDR → RegFile (WB load) ──────────────────────────────
        // MDR left → left stub → up lane LANE_BOT → up to RegFile bottom
        boolean wbLoad = wb && cpu.instrType == MIPSProcessor.InstrType.LOAD;
        int mdrLx = lx(MDR_BOX); int mdrTop = MDR_BOX[1];
        int rfBot = by(REGF_BOX); int rfCx   = cx(REGF_BOX);
        // path: lx(MDR) → left stub → up to rfBot → right/left to rfCx
        int laneY = LANE_BOT + 5;
        polyWire(g2, wbLoad, WIRE_WB,
                 mdrLx, mdrCy,
                 mdrLx-18, mdrCy,
                 mdrLx-18, rfBot+18,
                 rfCx, rfBot+18,
                 rfCx, rfBot);

        // ── 10. ALUOut → RegFile (WB R-type / store) ────────────────
        boolean wbALU = wb && cpu.instrType != MIPSProcessor.InstrType.LOAD;
        int aluOutCx = cx(ALUOUT_BOX); int aluOutTop = ALUOUT_BOX[1];
        int rfBotY   = by(REGF_BOX);
        // path: top of ALUOut → up to rfBotY
        polyWire(g2, wbALU, WIRE_WB,
                 aluOutCx, aluOutTop,
                 aluOutCx, rfBotY + 18,
                 rfCx,    rfBotY + 18,
                 rfCx,    rfBotY);

        // ── 11. PC feedback: ALU → PC (branch / PC+4) ──────────────
        // Route over the top via LANE_TOP
        int pcTopCx = cx(PC_BOX); int pcTop = PC_BOX[1];
        int aluTopCx = cx(ALU_BOX); int aluTop = ALU_BOX[1];
        polyWire(g2, fetch, WIRE_DATA,
                 aluTopCx, aluTop,
                 aluTopCx, LANE_TOP,
                 pcTopCx,  LANE_TOP,
                 pcTopCx,  pcTop);

        // ── 12. B-latch → Data Memory (store data) ──────────────────
        int bRx = rx(B_LATCH); int bCy = cy(B_LATCH);
        // go right past ALUOUT, then up to DMEM left at mid
        int dmemLx = lx(DMEM_BOX); int dmemStorY = DMEM_BOX[1] + 70;
        int bridgeX = ALUOUT_BOX[0] + ALUOUT_BOX[2] + 20;
        polyWire(g2, memAcc && !loadActive, WIRE_DATA,
                 bRx,     bCy,
                 bridgeX, bCy,
                 bridgeX, dmemStorY,
                 dmemLx,  dmemStorY);
    }

    // ─── Wire helpers ─────────────────────────────────────────────────

    /** Simple horizontal elbow: goes H from (x1,y1) then H to (x2,y2),
     *  bending vertically in the middle. */
    private void hElbow(Graphics2D g2, int x1, int y1, int x2, int y2,
                        boolean active, Color col) {
        if (y1 == y2) {
            segment(g2, x1, y1, x2, y2, active, col);
            if (active) arrowTip(g2, x1, y1, x2, y2, col);
            return;
        }
        int mx = (x1+x2)/2;
        polyWire(g2, active, col, x1,y1, mx,y1, mx,y2, x2,y2);
    }

    /** Elbow from (x1,y1) going right then down/up then right to (x2,y2). */
    private void elbow(Graphics2D g2, int x1, int y1, int x2, int y2,
                       boolean active, Color col) {
        polyWire(g2, active, col, x1, y1, x2, y1, x2, y2);
    }

    /** Elbow that routes via an explicit intermediate horizontal lane y=laneY. */
    private void vElbowDown(Graphics2D g2, int x1, int y1, int x2, int y2,
                             int laneY, boolean active, Color col) {
        polyWire(g2, active, col, x1, y1, x1, laneY, x2, laneY, x2, y2);
    }

    /** Draw a multi-segment polyline wire given flat (x,y,x,y,...) coords. */
    private void polyWire(Graphics2D g2, boolean active, Color col, int... pts) {
        Color c = active ? col : WIRE_OFF;
        // shadow pass
        g2.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(new Color(5, 8, 14, 200));
        for (int i=0; i<pts.length-2; i+=2)
            g2.drawLine(pts[i], pts[i+1], pts[i+2], pts[i+3]);
        // colour pass
        g2.setStroke(new BasicStroke(active?2.5f:1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(c);
        for (int i=0; i<pts.length-2; i+=2)
            g2.drawLine(pts[i], pts[i+1], pts[i+2], pts[i+3]);
        // arrowhead on last segment
        if (active) {
            int n = pts.length;
            arrowTip(g2, pts[n-4], pts[n-3], pts[n-2], pts[n-1], c);
        }
    }

    private void segment(Graphics2D g2, int x1, int y1, int x2, int y2,
                         boolean active, Color col) {
        g2.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(new Color(5,8,14,200));
        g2.drawLine(x1, y1, x2, y2);
        g2.setStroke(new BasicStroke(active?2.5f:1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(active ? col : WIRE_OFF);
        g2.drawLine(x1, y1, x2, y2);
    }

    private void arrowTip(Graphics2D g2, int x1, int y1, int x2, int y2, Color fill) {
        double angle = Math.atan2(y2-y1, x2-x1);
        int s = 8;
        int[] xp = {x2, x2-(int)(s*Math.cos(angle-0.42)), x2-(int)(s*Math.cos(angle+0.42))};
        int[] yp = {y2, y2-(int)(s*Math.sin(angle-0.42)), y2-(int)(s*Math.sin(angle+0.42))};
        g2.setColor(new Color(5,8,14,220));
        g2.fillPolygon(xp, yp, 3);
        int sh = 2;
        int[] xp2 = {x2-(int)(sh*Math.cos(angle)), xp[1]+(int)(sh*Math.cos(angle)),  xp[2]+(int)(sh*Math.cos(angle))};
        int[] yp2 = {y2-(int)(sh*Math.sin(angle)), yp[1]+(int)(sh*Math.sin(angle)),  yp[2]+(int)(sh*Math.sin(angle))};
        g2.setColor(fill);
        g2.fillPolygon(xp2, yp2, 3);
    }

    // ─── Box edge helpers ─────────────────────────────────────────────
    private static int rx(int[] b) { return b[0]+b[2]; }       // right-x
    private static int lx(int[] b) { return b[0]; }            // left-x
    private static int cx(int[] b) { return b[0]+b[2]/2; }     // centre-x
    private static int cy(int[] b) { return b[1]+b[3]/2; }     // centre-y
    private static int by(int[] b) { return b[1]+b[3]; }       // bottom-y

    // ─── Control Signal Panel ─────────────────────────────────────────
    private void drawControlSignals(Graphics2D g2) {
        int panelX=10, panelY=370, panelW=880, panelH=120;
        g2.setColor(CTRL_PANEL);
        g2.fillRoundRect(panelX, panelY, panelW, panelH, 8, 8);
        g2.setColor(new Color(50,70,110));
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(panelX, panelY, panelW, panelH, 8, 8);

        g2.setFont(new Font("Segoe UI", Font.BOLD, 9));
        g2.setColor(new Color(130,155,200));
        g2.drawString("CONTROL SIGNALS", panelX+8, panelY+13);

        String[] sigs = {
            "IorD="+b2i(cpu.IorD),
            "MemRead="+b2i(cpu.MemRead),
            "MemWrite="+b2i(cpu.MemWrite),
            "IRWrite="+b2i(cpu.IRWrite),
            "RegDst="+b2i(cpu.RegDst),
            "RegWrite="+b2i(cpu.RegWrite),
            "ALUSrcA="+b2i(cpu.ALUSrcA),
            "ALUSrcB="+cpu.ALUSrcB,
            "ALUOp="+cpu.ALUOp,
            "MemtoReg="+b2i(cpu.MemtoReg),
            "PCWrite="+b2i(cpu.PCWrite),
            "PCSource="+b2i(cpu.PCSource),
        };

        g2.setFont(new Font("Consolas", Font.PLAIN, 10));
        int col=0, row=0;
        int colW = 140, rowH = 16;
        for (String sig : sigs) {
            boolean on = sig.contains("=1") || (sig.contains("=") && !sig.endsWith("=0") && !sig.endsWith("=00"));
            g2.setColor(on ? WIRE_ON : WIRE_OFF);
            g2.drawString(sig, panelX+10 + col*colW, panelY+26 + row*rowH);
            col++;
            if (col >= 6) { col=0; row++; }
        }

        // Stage indicator
        g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
        g2.setColor(ACTIVE_BD);
        String stage = "Stage: " + cpu.currentStage.name().replace('_',' ');
        g2.drawString(stage, panelX + panelW - 200, panelY + 13);
    }

    private void drawTitle(Graphics2D g2) {
        g2.setFont(new Font("Segoe UI", Font.BOLD, 13));
        g2.setColor(new Color(160, 190, 255));
        g2.drawString("Multi-Cycle MIPS Datapath", 10, 26);
        g2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        g2.setColor(TEXT_SEC);
        g2.drawString("Active wires highlighted  ●", 210, 26);
    }

    private void centreString(Graphics2D g2, String s, int cx, int y) {
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(s, cx - fm.stringWidth(s)/2, y);
    }

    private static int b2i(boolean b) { return b ? 1 : 0; }
}