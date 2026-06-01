package visualizer;

import java.util.*;

public class MIPSProcessor {

    // ── CPU State ────────────────────────────────────────────────────
    public enum Stage {
        FETCH, DECODE, EXECUTE, MEMORY_ACCESS, WRITE_BACK;
        public String label() {
            return switch (this) {
                case FETCH         -> "S0: FETCH";
                case DECODE        -> "S1: DECODE";
                case EXECUTE       -> "S2: EXECUTE (ALU)";
                case MEMORY_ACCESS -> "S3/S4: MEMORY ACCESS";
                case WRITE_BACK    -> "S5/S6: WRITE BACK";
            };
        }
    }

    public enum InstrType { R_TYPE, LOAD, STORE, BRANCH, JUMP, UNKNOWN }

    // ── Registers ────────────────────────────────────────────────────
    public int[] registers = new int[32];
    public int   PC        = 0x00400000;
    public int   IR        = 0;          // Instruction Register
    public int   MDR       = 0;          // Memory Data Register
    public long  ALUOut    = 0;
    public int   A         = 0, B = 0;   // ALU input latches

    // ── Control Signals ──────────────────────────────────────────────
    public boolean IorD, MemRead, MemWrite, IRWrite, RegDst, RegWrite;
    public boolean ALUSrcA, MemtoReg, PCWrite, PCWriteCond, PCSource;
    public int     ALUSrcB; // 0-3
    public int     ALUOp;   // 0-3

    // ── Memory (256 words) ───────────────────────────────────────────
    public Map<Integer, Integer> dataMemory = new LinkedHashMap<>();
    public List<Integer>         program    = new ArrayList<>();

    // ── Simulation State ─────────────────────────────────────────────
    public Stage   currentStage   = Stage.FETCH;
    public int     cycle          = 0;
    public int     instrIndex     = 0;   // which instruction is executing
    public boolean halted         = false;

    // ── Decoded fields ───────────────────────────────────────────────
    public int opcode, rs, rt, rd, shamt, funct, imm, signExtImm;
    public InstrType instrType = InstrType.UNKNOWN;
    public String    instrName = "";

    // ── Constructor: seed memory & registers ─────────────────────────
    public MIPSProcessor() {
        reset();
    }

    public void reset() {
        registers = new int[32];
        PC        = 0x00400000;
        IR = MDR = A = B = 0; ALUOut = 0;
        currentStage = Stage.FETCH;
        cycle        = 0;
        instrIndex   = 0;
        halted       = false;
        dataMemory.clear();
        // seed some data memory
        for (int i = 0; i < 8; i++)
            dataMemory.put(0x10000000 + i * 4, 0xDEADBEEF - i * 0x1111);
        // seed registers (match MARS defaults roughly)
        registers[29] = 0x7FFFEFFC; // $sp
        registers[28] = 0x10008000; // $gp
        loadDefaultProgram();
        clearControlSignals();
    }

    private void loadDefaultProgram() {
        program.clear();
        // LW $t0, 0($s0)   → opcode=35, rs=16, rt=8,  imm=0
        // LW $t1, 0($s1)   → opcode=35, rs=17, rt=9,  imm=0
        // ADD $t2,$t0,$t1  → opcode=0,  rs=8,  rt=9,  rd=10, funct=32
        // SW $t2, 0($s2)   → opcode=43, rs=18, rt=10, imm=0
        // BEQ $t0,$t1,2    → opcode=4,  rs=8,  rt=9,  imm=2
        // J   0x00400020   → opcode=2,  target=0x100008
        registers[16] = 0x10000000;
        registers[17] = 0x10000004;
        registers[18] = 0x10000008;
        dataMemory.put(0x10000000, 5);
        dataMemory.put(0x10000004, 3);

        program.add(encodeI(35, 16, 8,  0));  // LW  $t0,0($s0)
        program.add(encodeI(35, 17, 9,  0));  // LW  $t1,0($s1)
        program.add(encodeR( 8,  9, 10, 32)); // ADD $t2,$t0,$t1
        program.add(encodeI(43, 18, 10, 0));  // SW  $t2,0($s2)
        program.add(encodeI( 4,  8,  9, 2));  // BEQ $t0,$t1,2
        program.add(encodeJ( 2, 0x100008));   // J   start
    }

    // ── Encoding helpers ─────────────────────────────────────────────
    private int encodeR(int rs, int rt, int rd, int funct) {
        return (rs<<21)|(rt<<16)|(rd<<11)|funct;
    }
    private int encodeI(int op, int rs, int rt, int imm) {
        return (op<<26)|(rs<<21)|(rt<<16)|(imm & 0xFFFF);
    }
    private int encodeJ(int op, int target) {
        return (op<<26)|(target & 0x3FFFFFF);
    }

    public void loadProgram(List<Integer> instructions) {
        program.clear();
        program.addAll(instructions);
        reset();
    }

    // ── Single-cycle step: advances ONE stage ─────────────────────────
    public String stepCycle() {
        if (halted) return "CPU halted.";
        cycle++;
        String log;
        switch (currentStage) {
            case FETCH         -> { log = doFetch();        currentStage = Stage.DECODE; }
            case DECODE        -> { log = doDecode();       currentStage = nextAfterDecode(); }
            case EXECUTE       -> { log = doExecute();      currentStage = nextAfterExecute(); }
            case MEMORY_ACCESS -> { log = doMemoryAccess(); currentStage = nextAfterMemory(); }
            case WRITE_BACK    -> { log = doWriteBack();    currentStage = Stage.FETCH; instrIndex++; }
            default            -> { log = "Unknown stage."; halted = true; }
        }
        if (instrIndex >= program.size()) halted = true;
        return log;
    }

    // ── Full instruction step ─────────────────────────────────────────
    public String stepInstruction() {
        if (halted) return "CPU halted.";
        int startInstr = instrIndex;
        StringBuilder sb = new StringBuilder();
        while (!halted && instrIndex == startInstr) {
            sb.append(stepCycle()).append("\n");
        }
        return sb.toString().trim();
    }

    // ──────────────────────────────────────────────────────────────────
    //  Stage implementations
    // ──────────────────────────────────────────────────────────────────

    private String doFetch() {
        clearControlSignals();
        // Control: IorD=0, MemRead=1, IRWrite=1, ALUSrcA=0, ALUSrcB=01, ALUOp=00, PCWrite=1, PCSource=0
        IorD=false; MemRead=true; IRWrite=true;
        ALUSrcA=false; ALUSrcB=1; ALUOp=0; PCWrite=true; PCSource=false;

        int addr = PC;
        int wordIdx = (addr - 0x00400000) / 4;
        if (wordIdx < 0 || wordIdx >= program.size()) { halted=true; return "FETCH: PC out of bounds → halted."; }
        IR     = program.get(wordIdx);
        ALUOut = (addr + 4);
        PC     = (int) ALUOut;
        return String.format("FETCH: PC=0x%08X  IR=0x%08X  PC→0x%08X", addr, IR, PC);
    }

    private String doDecode() {
        clearControlSignals();
        // Control: IorD=0, MemRead=1, IRWrite=0 (same as FETCH minus writes)
        MemRead=true;
        opcode    = (IR >>> 26) & 0x3F;
        rs        = (IR >>> 21) & 0x1F;
        rt        = (IR >>> 16) & 0x1F;
        rd        = (IR >>> 11) & 0x1F;
        shamt     = (IR >>>  6) & 0x1F;
        funct     =  IR         & 0x3F;
        imm       =  IR         & 0xFFFF;
        signExtImm = (short) imm;
        A = registers[rs];
        B = registers[rt];
        ALUOut = (int)(PC + (signExtImm << 2));   // branch target precomputed
        classifyInstruction();
        return String.format("DECODE: %s  rs=$%d=%d  rt=$%d=%d  imm=%d",
                instrName, rs, A, rt, B, signExtImm);
    }

    private void classifyInstruction() {
        if (opcode == 0) {
            instrType = InstrType.R_TYPE;
            instrName = switch (funct) {
                case 32 -> "ADD"; case 34 -> "SUB"; case 36 -> "AND";
                case 37 -> "OR";  case 42 -> "SLT"; case 0  -> "SLL";
                case 2  -> "SRL"; default  -> "R?";
            };
        } else {
            instrType = switch (opcode) {
                case 35 -> InstrType.LOAD;
                case 43 -> InstrType.STORE;
                case 4,5 -> InstrType.BRANCH;
                case 2,3 -> InstrType.JUMP;
                default  -> InstrType.UNKNOWN;
            };
            instrName = switch (opcode) {
                case 35 -> "LW";  case 43 -> "SW";
                case 4  -> "BEQ"; case 5  -> "BNE";
                case 8  -> "ADDI";case 9  -> "ADDIU";
                case 13 -> "ORI"; case 2  -> "J";
                case 3  -> "JAL"; default -> "I?";
            };
        }
    }

    private Stage nextAfterDecode() {
        return switch (instrType) {
            case JUMP -> { doJump(); yield Stage.FETCH; }
            default   -> Stage.EXECUTE;
        };
    }

    private String doExecute() {
        clearControlSignals();
        ALUSrcA=true;
        long aVal = A, bVal;
        switch (instrType) {
            case R_TYPE -> { ALUSrcB=0; RegDst=true;  ALUOp=2; bVal=B; }
            case LOAD, STORE -> { ALUSrcB=2; ALUOp=0; bVal=signExtImm; }
            case BRANCH -> { ALUSrcB=0; ALUOp=1; bVal=B; }
            default     -> { ALUSrcB=2; ALUOp=0; bVal=signExtImm; }
        }
        // For branches, keep precomputed ALUOut (branch target) from DECODE, just compute comparison
        if (instrType != InstrType.BRANCH) {
            ALUOut = aluCompute(aVal, bVal);
            return String.format("EXECUTE: A=%d  B=%d  ALUOut=%d  (op=%s)", A, (int)bVal, ALUOut, instrName);
        } else {
            // For branches: A - B determines if taken, but ALUOut remains the branch target from DECODE
            long comparison = aluCompute(aVal, bVal);
            return String.format("EXECUTE: A=%d  B=%d  comparison=%d  (target precomputed in ALUOut)", A, (int)bVal, comparison);
        }
    }

    private long aluCompute(long a, long b) {
        return switch (instrType) {
            case R_TYPE -> switch (funct) {
                case 32,33 -> a + b;
                case 34,35 -> a - b;
                case 36    -> a & b;
                case 37    -> a | b;
                case 42    -> (a < b) ? 1 : 0;
                case 0     -> b << shamt;
                case 2     -> b >>> shamt;
                default    -> a + b;
            };
            case BRANCH -> a - b;
            default     -> a + b;   // address computation for LW/SW/ADDI
        };
    }

    private Stage nextAfterExecute() {
        return switch (instrType) {
            case LOAD, STORE -> Stage.MEMORY_ACCESS;
            case BRANCH      -> {
                // Compute the comparison result (A - B)
                long comparison = A - B;
                boolean taken = (comparison == 0);  // BEQ
                if (opcode == 5) taken = !taken; // BNE
                // If taken, use the precomputed branch target (in ALUOut from DECODE)
                // If not taken, PC remains as is (already incremented to next instruction)
                if (taken) {
                    PC = (int) ALUOut;  // Use the precomputed branch target
                }
                yield Stage.FETCH;
            }
            default -> Stage.WRITE_BACK;
        };
    }

    private String doMemoryAccess() {
        clearControlSignals();
        int addr = (int) ALUOut;
        if (instrType == InstrType.LOAD) {
            MemRead=true; IorD=true;
            MDR = dataMemory.getOrDefault(addr, 0);
            return String.format("MEM READ: addr=0x%08X  MDR=%d", addr, MDR);
        } else {
            MemWrite=true; IorD=true;
            dataMemory.put(addr, B);
            return String.format("MEM WRITE: addr=0x%08X  data=%d", addr, B);
        }
    }

    private Stage nextAfterMemory() {
        return (instrType == InstrType.LOAD) ? Stage.WRITE_BACK : Stage.FETCH;
    }

    private String doWriteBack() {
        clearControlSignals();
        RegWrite=true;
        int destReg, value;
        if (instrType == InstrType.LOAD) {
            MemtoReg=true; destReg=rt; value=MDR;
        } else {
            MemtoReg=false;
            destReg = (instrType==InstrType.R_TYPE) ? rd : rt;
            value   = (int) ALUOut;
        }
        if (destReg != 0) registers[destReg] = value;
        return String.format("WRITE BACK: $%d ← %d", destReg, value);
    }

    private void doJump() {
        int target = (IR & 0x3FFFFFF) << 2;
        PC = (PC & 0xF0000000) | target;
    }

    private void clearControlSignals() {
        IorD=false; MemRead=false; MemWrite=false; IRWrite=false;
        RegDst=false; RegWrite=false; ALUSrcA=false; MemtoReg=false;
        PCWrite=false; PCWriteCond=false; PCSource=false;
        ALUSrcB=0; ALUOp=0;
    }

    // ── Assembler: parse simple MIPS text ────────────────────────────
    public static List<Integer> assemble(String source) throws Exception {
        List<Integer> instrs = new ArrayList<>();
        Map<String,Integer> labels = new HashMap<>();
        List<String[]> lines = new ArrayList<>();

        // First pass: collect labels
        int lineNum = 0;
        for (String raw : source.split("\n")) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            if (line.contains(":")) {
                String label = line.substring(0, line.indexOf(':')).trim();
                labels.put(label, lineNum);
                line = line.substring(line.indexOf(':')+1).trim();
                if (line.isEmpty()) continue;
            }
            lines.add(new String[]{line});
            lineNum++;
        }

        // Second pass: encode
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i)[0].replaceAll(",", " ").replaceAll("\\s+", " ").trim();
            String[] tok = line.split(" ");
            String mnem = tok[0].toUpperCase();
            instrs.add(encodeAsm(mnem, tok, i, labels));
        }
        return instrs;
    }

    private static int encodeAsm(String mnem, String[] tok, int pc, Map<String,Integer> labels) throws Exception {
        return switch (mnem) {
            case "ADD"  -> rType(tok, 32);
            case "SUB"  -> rType(tok, 34);
            case "AND"  -> rType(tok, 36);
            case "OR"   -> rType(tok, 37);
            case "SLT"  -> rType(tok, 42);
            case "SLL"  -> shiftType(tok, 0);
            case "SRL"  -> shiftType(tok, 2);
            case "LW"   -> iType(35, tok);
            case "SW"   -> iType(43, tok);
            case "ADDI" -> iTypeNormal(8,  tok);
            case "ORI"  -> iTypeNormal(13, tok);
            case "BEQ"  -> branchType(4, tok, pc, labels);
            case "BNE"  -> branchType(5, tok, pc, labels);
            case "J"    -> jumpType(2, tok, labels);
            case "JAL"  -> jumpType(3, tok, labels);
            case "NOP"  -> 0;
            default -> throw new Exception("Unknown mnemonic: " + mnem);
        };
    }

    private static int regNum(String s) {
        s = s.trim().replace("$","");
        return switch (s) {
            case "zero","0" -> 0; case "at","1"  -> 1;
            case "v0","2"   -> 2; case "v1","3"  -> 3;
            case "a0","4"   -> 4; case "a1","5"  -> 5;
            case "a2","6"   -> 6; case "a3","7"  -> 7;
            case "t0","8"   -> 8; case "t1","9"  -> 9;
            case "t2","10"  ->10; case "t3","11" ->11;
            case "t4","12"  ->12; case "t5","13" ->13;
            case "t6","14"  ->14; case "t7","15" ->15;
            case "s0","16"  ->16; case "s1","17" ->17;
            case "s2","18"  ->18; case "s3","19" ->19;
            case "s4","20"  ->20; case "s5","21" ->21;
            case "s6","22"  ->22; case "s7","23" ->23;
            case "t8","24"  ->24; case "t9","25" ->25;
            case "k0","26"  ->26; case "k1","27" ->27;
            case "gp","28"  ->28; case "sp","29" ->29;
            case "fp","30"  ->30; case "ra","31" ->31;
            default -> Integer.parseInt(s);
        };
    }

    private static int rType(String[] t, int fn) throws Exception {
        // ADD $rd, $rs, $rt
        int rd=regNum(t[1]), rs=regNum(t[2]), rt=regNum(t[3]);
        return (rs<<21)|(rt<<16)|(rd<<11)|fn;
    }
    private static int shiftType(String[] t, int fn) throws Exception {
        int rd=regNum(t[1]), rt=regNum(t[2]);
        int sa=Integer.parseInt(t[3].trim());
        return (rt<<16)|(rd<<11)|(sa<<6)|fn;
    }
    private static int iType(int op, String[] t) throws Exception {
        // LW/SW $rt, offset($rs)
        String rest = t[2].trim();
        int paren = rest.indexOf('(');
        int off   = Integer.parseInt(rest.substring(0, paren));
        int rs    = regNum(rest.substring(paren+1, rest.length()-1));
        int rt    = regNum(t[1]);
        return (op<<26)|(rs<<21)|(rt<<16)|(off & 0xFFFF);
    }
    private static int iTypeNormal(int op, String[] t) throws Exception {
        int rt=regNum(t[1]), rs=regNum(t[2]);
        int imm=Integer.parseInt(t[3].trim()) & 0xFFFF;
        return (op<<26)|(rs<<21)|(rt<<16)|imm;
    }
    private static int branchType(int op, String[] t, int pc, Map<String,Integer> labels) throws Exception {
        int rs=regNum(t[1]), rt=regNum(t[2]);
        int offset;
        try { offset=Integer.parseInt(t[3].trim()); }
        catch (NumberFormatException e) {
            int target=labels.getOrDefault(t[3].trim(), pc+1);
            offset = target - pc - 1;
        }
        return (op<<26)|(rs<<21)|(rt<<16)|(offset & 0xFFFF);
    }
    private static int jumpType(int op, String[] t, Map<String,Integer> labels) throws Exception {
        int target;
        try { target = (int)(Long.decode(t[1].trim()) >>> 2) & 0x3FFFFFF; }
        catch (NumberFormatException e) { target = labels.getOrDefault(t[1].trim(), 0); }
        return (op<<26)|target;
    }

    // ── Helpers ───────────────────────────────────────────────────────
    public String getInstructionString() {
        if (instrIndex >= program.size()) return "(end)";
        return disassemble(program.get(instrIndex));
    }

    public String disassemble(int instr) {
        int op   = (instr>>>26)&0x3F;
        int rs   = (instr>>>21)&0x1F;
        int rt   = (instr>>>16)&0x1F;
        int rd   = (instr>>>11)&0x1F;
        int fn   =  instr      &0x3F;
        int imm  = (short)(instr&0xFFFF);
        if (op==0) {
            String mnem = switch(fn){case 32->"ADD";case 34->"SUB";case 36->"AND";case 37->"OR";case 42->"SLT";default->"R";};
            return String.format("%s $%d,$%d,$%d",mnem,rd,rs,rt);
        }
        return switch(op){
            case 35->String.format("LW $%d,%d($%d)",rt,imm,rs);
            case 43->String.format("SW $%d,%d($%d)",rt,imm,rs);
            case 4 ->String.format("BEQ $%d,$%d,%d",rs,rt,imm);
            case 5 ->String.format("BNE $%d,$%d,%d",rs,rt,imm);
            case 8 ->String.format("ADDI $%d,$%d,%d",rt,rs,imm);
            case 2 ->String.format("J 0x%07X",(instr&0x3FFFFFF)<<2);
            case 3 ->String.format("JAL 0x%07X",(instr&0x3FFFFFF)<<2);
            default->String.format("0x%08X",instr);
        };
    }

    public static String regName(int n) {
        String[] names = {"zero","at","v0","v1","a0","a1","a2","a3",
                "t0","t1","t2","t3","t4","t5","t6","t7",
                "s0","s1","s2","s3","s4","s5","s6","s7",
                "t8","t9","k0","k1","gp","sp","fp","ra"};
        return (n>=0 && n<32) ? "$"+names[n] : "$?";
    }
}
