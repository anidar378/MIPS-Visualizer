# AI Agent Prompt: MIPS Multi-Cycle Processor Visualizer

## System Context

You are assisting with maintenance, debugging, and enhancement of a **MIPS Multi-Cycle Processor Visualizer** — a Java Swing GUI application that simulates a cycle-accurate MIPS processor. Your task is to understand, modify, and improve this project.

---

## Project Identity

**Name**: MIPS Multi-Cycle Processor Visualizer  
**Language**: Java 11+  
**Framework**: Java Swing (Javax.Swing)  
**Architecture**: 5-stage multi-cycle MIPS processor simulator  
**Total Code**: ~1,800 lines across 8 Java files  
**Purpose**: Educational tool to teach CPU architecture, instruction execution, and datapath visualization

---

## Directory Structure

```
MIPSVisualizer_Full/
├── src/visualizer/
│   ├── Main.java                      # Entry point (Swing EDT launcher)
│   ├── ProcessorVisualizerFrame.java  # Main UI frame + event orchestration
│   ├── MIPSProcessor.java             # CPU simulation engine (core logic)
│   ├── DatapathPanel.java             # Datapath visualization (wires + components)
│   ├── StateMachinePanel.java         # State machine diagram
│   ├── RegisterMemoryPanel.java       # Register file & memory tables
│   ├── ControlPanel.java              # User controls (buttons, program loader)
│   └── LogPanel.java                  # Execution trace log
├── out/                               # Compiled .class files (build output)
├── build.sh                           # Unix build script
├── run.bat                            # Windows batch runner
├── manifest.txt                       # JAR manifest
├── README.md                          # User documentation
└── PROJECT_REPORT.md                  # Detailed project report
```

---

## Core Architecture: 5-Stage Pipeline

The processor implements these five stages (each takes 1 cycle):

### Stage 0: FETCH
- Load instruction from memory: `IR ← Mem[PC]`
- Increment PC: `PC ← PC + 4`
- **Duration**: 1 cycle

### Stage 1: DECODE
- Read registers: `A ← Reg[rs]`, `B ← Reg[rt]`
- Sign-extend immediate: `signExtImm ← (short)imm`
- Precompute branch target: `ALUOut ← PC + (signExtImm << 2)`
- Classify instruction type (R/I/J/Branch/Load/Store)
- **Duration**: 1 cycle

### Stage 2: EXECUTE
- R-Type: `ALUOut ← A op B` (ADD, SUB, AND, OR, SLT, shifts)
- Load/Store: `ALUOut ← A + signExtImm` (address computation)
- Branch: Use precomputed ALUOut, compute A - B to determine if taken
- **Duration**: 1 cycle

### Stage 3: MEMORY_ACCESS
- Load: `MDR ← Memory[ALUOut]`
- Store: `Memory[ALUOut] ← B`
- **Duration**: 1 cycle (skipped for R-type/branches)

### Stage 4: WRITE_BACK
- Load: `Reg[rt] ← MDR`
- R-Type: `Reg[rd] ← ALUOut`
- **Duration**: 1 cycle (skipped for stores/branches)

---

## Class Responsibilities

### MIPSProcessor.java — CPU Simulation Engine

**Key Public Fields** (CPU state):
```java
public int[] registers = new int[32];        // 32 MIPS registers
public int PC = 0x00400000;                  // Program Counter
public int IR = 0;                           // Instruction Register
public int MDR = 0;                          // Memory Data Register
public long ALUOut = 0;                      // ALU Output latch
public int A = 0, B = 0;                     // ALU input latches

public Map<Integer, Integer> dataMemory;     // Address-keyed memory
public List<Integer> program;                // Loaded instructions

public Stage currentStage;                   // Current pipeline stage
public int cycle = 0;                        // Cycle counter
public boolean halted = false;               // Execution complete flag

// Control signals (set by each stage)
public boolean IorD, MemRead, MemWrite, IRWrite, RegDst, RegWrite, ...
public int ALUSrcB, ALUOp;
```

**Key Public Methods:**
- `stepCycle()` — Execute current stage, advance to next, return log message
- `stepInstruction()` — Execute all 5 stages for one instruction
- `doFetch()`, `doDecode()`, `doExecute()`, `doMemoryAccess()`, `doWriteBack()` — Stage implementations
- `reset()` — Clear all state, reload default program
- `loadProgram(List<Integer>)` — Load custom instructions
- `assemble(String source)` — Parse MIPS assembly text → binary instructions

**Instruction Support:**
- R-Type: `ADD $d,$s,$t | SUB | AND | OR | SLT | SLL | SRL`
- I-Type: `LW $t,off($s) | SW | ADDI | ORI | BEQ $s,$t,off | BNE`
- J-Type: `J target | JAL target`
- Special: `NOP`

---

### ProcessorVisualizerFrame.java — Main UI Container

**Layout:**
```
┌─ Top Row (62% height) ──────────────────────┐
│ Control (32%)│ State Machine (38%)│ Datapath│
├─ Bottom Row (38% height) ────────────────────┤
│  Register/Memory (65%)  │  Execution Log     │
└──────────────────────────────────────────────┘
```

**Key Methods:**
- `stepCycle()` — Step one cycle, refresh all panels with executed stage
- `stepInstruction()` — Step one full instruction
- `reset()` — Clear CPU state
- `loadProgram(List<Integer>)` — Load custom program
- `refreshAll(Stage displayStage)` — Repaint all panels

**Event Handlers:**
- F5 → Reset
- F7 → Step Cycle
- F8 → Step Instruction
- Menu items trigger same actions

---

### DatapathPanel.java — Datapath Visualization

**Component Positions:**
- PC_BOX at (20, 200)
- MEM_BOX at (100, 160)
- IR_BOX at (230, 200)
- REGF_BOX at (380, 140) — Register File
- ALU_BOX at (530, 155)
- ALUOUT_BOX at (530, 290)
- DATMEM_BOX at (660, 200) — Data Memory
- MDR_BOX at (230, 300)
- A_LATCH, B_LATCH at (380, 310/354)

**Wire Connections** (drawn when stage is active):
- FETCH: PC → Memory → IR
- DECODE: IR → RegFile; precompute branch target in ALU
- EXECUTE: RegFile → ALU → ALUOut
- MEMORY_ACCESS: ALUOut → DataMemory; DataMemory → MDR
- WRITE_BACK: MDR/ALUOut → RegFile

**Rendering Layers:**
1. Components drawn first (boxes, values, labels)
2. Wires drawn on top with:
   - Outer glow: 6px dark stroke (Color 8,10,16)
   - Inner wire: 3px colored stroke (red=active, gray=inactive)
3. Control signals displayed at bottom

---

### RegisterMemoryPanel.java — State Display Tables

**Registers Table:**
- Shows: Name ($x), Register #, Hex value, Decimal value
- Displays: Important registers (zero, t0-t9, s0-s7, gp, sp, fp, ra) + any non-zero
- Auto-sorts by register number

**Memory Table:**
- Shows: Address (hex), Data (hex), Data (decimal)
- Displays: All entries in dataMemory map
- Updates after each cycle

**Status Bar:**
- State label: Current or executed stage (e.g., "S2: EXECUTE (ALU)")
- Cycle label: `Cycle: N`
- Instruction label: Current mnemonic (e.g., "ADD $t2,$t0,$t1")

---

### StateMachinePanel.java — State Diagram

**States Rendered:**
- S0: FETCH
- S1: DECODE
- S2: EXECUTE
- S3/S4: MEMORY_ACCESS
- S5/S6: WRITE_BACK

**Transitions:**
- Determined by instruction type (`instrType` enum)
- JUMP instructions: DECODE → FETCH (skip EXECUTE)
- LOAD/STORE: EXECUTE → MEMORY_ACCESS → WRITE_BACK → FETCH
- R-Type/I-Arithmetic: EXECUTE → WRITE_BACK → FETCH
- BRANCH: EXECUTE → FETCH (PC updated if taken)

---

### ControlPanel.java — User Controls

**Buttons:**
- Step Cycle (F7)
- Step Instruction (F8)
- Start/Stop (auto-step at configurable rate)
- Reset (F5)

**Program Loader:**
- Text area to paste assembly
- "Load Program" button to compile and load

---

### LogPanel.java — Execution Trace

**Output:**
- Cycle-by-stage logs (one line per cycle)
- Stage name + operation details
- Program load information

---

## Instruction Encoding

### R-Type Format
```
bits 31-26   bits 25-21   bits 20-16   bits 15-11   bits 10-6   bits 5-0
opcode(0)    rs           rt           rd           shamt       funct
```
- Encoding: `(rs<<21) | (rt<<16) | (rd<<11) | funct`

### I-Type Format
```
bits 31-26   bits 25-21   bits 20-16   bits 15-0
opcode       rs           rt           imm
```
- Encoding: `(opcode<<26) | (rs<<21) | (rt<<16) | (imm & 0xFFFF)`

### J-Type Format
```
bits 31-26   bits 25-0
opcode       target
```
- Encoding: `(opcode<<26) | (target & 0x3FFFFFF)`

**Opcodes:**
- 0 = R-Type
- 35 = LW, 43 = SW
- 4 = BEQ, 5 = BNE
- 8 = ADDI, 13 = ORI
- 2 = J, 3 = JAL

---

## Control Signal Combinations

| Stage | IorD | MemRd | MemWr | IRWr | RegWr | ALUSrcA | ALUSrcB | ALUOp | MemtoReg | PCWrite | Purpose |
|-------|------|-------|-------|------|-------|---------|---------|-------|----------|---------|---------|
| FETCH | 0    | 1     | 0     | 1    | 0     | 0       | 1       | 0     | X        | 1       | Load IR |
| DECODE| X    | 1     | 0     | 0    | 0     | 0       | X       | X     | X        | 0       | Prefetch next |
| EXEC-R| X    | 0     | 0     | 0    | 0     | 1       | 0       | 2     | X        | 0       | ALU op |
| EXEC-I| X    | 0     | 0     | 0    | 0     | 1       | 2       | 0     | X        | 0       | Address |
| MEM-R | 1    | 1     | 0     | 0    | 0     | X       | X       | X     | X        | 0       | Read mem |
| MEM-W | 1    | 0     | 1     | 0    | 0     | X       | X       | X     | X        | 0       | Write mem |
| WB-R  | X    | 0     | 0     | 0    | 1     | X       | X       | X     | 0        | 0       | Reg←ALUOut |
| WB-LD | X    | 0     | 0     | 0    | 1     | X       | X       | X     | 1        | 0       | Reg←MDR |

---

## Common Tasks & Where to Make Changes

### Task: Add a New Instruction
1. **Assembler**: Add case in `MIPSProcessor.encodeAsm()` method
2. **Disassembler**: Add case in `MIPSProcessor.disassemble()` method
3. **Classification**: Update `classifyInstruction()` to recognize opcode/funct
4. **Execution**: Add handler in appropriate stage (usually `doExecute()`)
5. **Test**: Load program with new instruction, step through and verify

### Task: Change Wire Color/Visibility
1. Edit `DatapathPanel.java`:
   - Modify `WIRE_ON`, `WIRE_OFF`, `WIRE_DATA` color constants at top
   - Adjust stroke widths in `wire()`, `wireCorner()` methods
   - Tweak outer glow color in `drawArrowTip()`

### Task: Add New Register Value Display
1. Edit `RegisterMemoryPanel.java`:
   - Modify `shown` Set in `refresh()` to include register number
   - Or modify the condition `if (cpu.registers[i] != 0)` to always show certain registers

### Task: Fix Execution Logic
1. Identify the stage causing issue (FETCH/DECODE/EXECUTE/MEM/WB)
2. Edit corresponding `do*()` method in `MIPSProcessor.java`
3. Check control signals being set
4. Verify register/memory updates
5. Recompile and test

### Task: Enhance Visual Layout
1. Edit `ProcessorVisualizerFrame.java` for overall layout changes
2. Edit specific panel files (DatapathPanel.java, etc.) for component positioning
3. Adjust JSplitPane divider weights for resize behavior

---

## Recent Fixes & Known Good Behaviors

### Fix 1: Wire Visibility (Latest)
**Status**: ✅ Implemented  
**File**: DatapathPanel.java, methods `wire()`, `wireCorner()`, `drawArrowTip()`  
**Change**: Dual-stroke rendering (6px glow + 3px inner), wires now draw on top of components  
**Result**: Wires always visible, never hidden behind boxes

### Fix 2: Branch Instructions (Latest)
**Status**: ✅ Implemented  
**File**: MIPSProcessor.java, methods `doDecode()`, `doExecute()`, `nextAfterExecute()`  
**Change**: Branch target precomputed in DECODE (stored in ALUOut), EXECUTE only compares, PC updated in nextAfterExecute if taken  
**Result**: BEQ/BNE now work correctly; jumps to target or falls through as expected

### Fix 3: Register/Memory Status Display (Latest)
**Status**: ✅ Implemented  
**File**: RegisterMemoryPanel.java, method `refresh(Stage displayStage)` + ProcessorVisualizerFrame.java  
**Change**: Overloaded refresh() to accept executed stage; ProcessorVisualizerFrame passes it  
**Result**: Status bar shows executed stage, not next stage; values match cycle

---

## Build & Run

### Compile
```bash
cd d:\Study\CA\MIPSVisualizer_Full
javac -d out/ src/visualizer/*.java
```

### Run
```bash
java -cp out visualizer.Main
```

### Expected Behavior
- Window opens with 5 panels (Control, State Machine, Datapath, Register/Memory, Log)
- Default program (LW, ADD, SW, BEQ) loaded
- F7/F8 buttons step through cycles
- Wires light up red on current stage connections
- Registers update after each cycle
- Log shows operation details

---

## Debugging Checklist

If something breaks, check these in order:

1. **Compilation errors**: Check Java syntax, missing semicolons, mismatched braces
2. **Runtime NullPointerException**: Check if MIPSProcessor is initialized before UI calls it
3. **Wires not showing**: Check `drawWires()` is called after `drawComponents()` in `paintComponent()`
4. **Values not updating**: Check `refresh()` is being called, and cycles are incrementing
5. **Stage transitions wrong**: Check `nextAfter*()` methods for correct Stage return values
6. **Branches not working**: Check DECODE precomputes target, EXECUTE doesn't overwrite, nextAfterExecute uses it
7. **UI not responsive**: Check if long operations are blocking Swing EDT (should be fast)

---

## Code Style & Conventions

- **Colors**: Defined as constants at top of panel classes (BG, WIRE_ON, TEXT_VAL, etc.)
- **Naming**: Camel case for methods/variables, UPPER_CASE for constants
- **Comments**: Extensive inline comments; stage blocks marked with `// ──────`
- **String formatting**: `String.format()` for hex/decimal display
- **Graphics**: Graphics2D g2 for all rendering; use `setColor()` before drawing

---

## Testing Workflow

1. **Unit Test**: Single instruction (e.g., just ADD)
   - Load: `ADD $t2, $t0, $t1`
   - Seed registers: `t0=5, t1=3`
   - Step 5 cycles
   - Verify: `t2 == 8`, wires light up correctly

2. **Integration Test**: Full default program
   - Load default (LW/ADD/SW/BEQ)
   - Step 20+ cycles
   - Verify: All registers/memory updated, wires correct, no crashes

3. **Edge Case**: Branch taken/not taken
   - Load: `BEQ $t0, $t1, target`
   - Test with equal values (taken) and unequal values (not taken)
   - Verify PC jumps or continues correctly

---

## Performance Notes

- Rendering is done in Swing EDT (should be fast for 5 components)
- CPU state update is negligible (integer math)
- Repaint called after each cycle (controlled by user stepping, not auto-loop)
- No threading issues (single-threaded Swing model)

---

## Documentation References

- **Detailed Report**: See PROJECT_REPORT.md in root directory
- **User Guide**: See README.md in root directory
- **Code Comments**: Extensive inline documentation in each .java file

---

## Contact & Support

For questions on specific functionality:
1. Check inline code comments first
2. Refer to PROJECT_REPORT.md for architecture details
3. Review the stage handler methods in MIPSProcessor.java
4. Check DatapathPanel.java comments for visual layout

---

## Summary for New Developers

**You are working with:**
- A 1,800-line Java Swing application
- 8 source files, each with clear responsibility
- A cycle-accurate MIPS simulator (5-stage multi-cycle)
- GUI visualization of CPU state + datapath

**Key files to know:**
1. **MIPSProcessor.java** — All CPU logic (80% of complexity)
2. **DatapathPanel.java** — Visual wiring (most rendering code)
3. **ProcessorVisualizerFrame.java** — UI orchestration & event flow

**Most common tasks:**
- Fixing stage logic → MIPSProcessor.java
- Fixing visuals → DatapathPanel.java
- Adding instructions → MIPSProcessor.java (assemble + execute)

**Always remember:**
- One cycle = one stage
- One instruction = 3-5 cycles
- Branch targets precomputed in DECODE
- Wires drawn last (on top)
- All state in MIPSProcessor; UI just renders it

---

**Version**: 1.2 (with wire visibility and branch fixes)  
**Last Updated**: May 19, 2026  
**Status**: Production (tested and working)
