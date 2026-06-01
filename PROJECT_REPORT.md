# MIPS Multi-Cycle Processor Visualizer - Project Report

## Executive Summary

The **MIPS Multi-Cycle Processor Visualizer** is an interactive Java Swing application that simulates a cycle-accurate MIPS multi-cycle processor based on the Patterson & Hennessy architecture. It provides real-time visual feedback of instruction execution, CPU state transitions, and datapath signal flow.

---

## Project Overview

### Purpose
This project helps students and engineers understand MIPS processor execution by:
- Visualizing the multi-cycle pipeline stage-by-stage
- Showing register and memory state changes at each cycle
- Displaying control signals and datapath wire connectivity
- Allowing step-by-step or full instruction execution
- Providing a clear state machine diagram of CPU states

### Technology Stack
- **Language**: Java 11+
- **GUI Framework**: Swing (JPanel, JTable, JSplitPane, JFrame)
- **Architecture**: 5-stage multi-cycle MIPS processor
- **Build**: Bash script (build.sh) and batch file (run.bat) for compilation and JAR creation

---

## Architecture & Components

### Project Structure
```
MIPSVisualizer_Full/
├── src/visualizer/
│   ├── Main.java                  # Application entry point
│   ├── ProcessorVisualizerFrame.java # Main UI container (14 panels layout)
│   ├── MIPSProcessor.java         # CPU simulation engine (cycle/instruction executor)
│   ├── DatapathPanel.java         # Visual datapath diagram (wires, boxes, components)
│   ├── StateMachinePanel.java     # State machine diagram (5 stages)
│   ├── RegisterMemoryPanel.java   # Register file & data memory tables
│   ├── ControlPanel.java          # Step/Start/Stop buttons + program loader
│   └── LogPanel.java              # Execution trace/log output
├── build.sh                       # Unix/Linux build script
├── run.bat                        # Windows batch runner
├── manifest.txt                   # JAR manifest file
└── README.md                      # User documentation
```

### Core Components

#### 1. **MIPSProcessor.java** (CPU Simulation Engine)
The heart of the project. Implements a cycle-accurate 5-stage MIPS processor.

**Key Classes & Enums:**
- `Stage`: FETCH, DECODE, EXECUTE, MEMORY_ACCESS, WRITE_BACK
- `InstrType`: R_TYPE, LOAD, STORE, BRANCH, JUMP, UNKNOWN

**Key State Variables:**
- **Registers**: `int[] registers[32]` — all 32 MIPS registers ($0-$31)
- **Memory**: `Map<Integer, Integer> dataMemory` — address-keyed data memory
- **CPU State**: 
  - `PC` (Program Counter)
  - `IR` (Instruction Register)
  - `MDR` (Memory Data Register)
  - `ALUOut` (ALU Output latch)
  - `A`, `B` (ALU input latches from register file)

**Control Signals:**
- `IorD`, `MemRead`, `MemWrite`, `IRWrite`, `RegDst`, `RegWrite`
- `ALUSrcA`, `ALUSrcB`, `ALUOp`, `MemtoReg`, `PCWrite`, `PCSource`, `PCWriteCond`

**Key Methods:**
- `stepCycle()` — Execute one stage, advance state machine
- `stepInstruction()` — Execute all stages for one instruction
- `doFetch()` — Stage 0: Load IR from memory, increment PC
- `doDecode()` — Stage 1: Read register file, decode opcode/fields
- `doExecute()` — Stage 2: ALU computation
- `doMemoryAccess()` — Stage 3: Load/Store memory operations
- `doWriteBack()` — Stage 4: Write results to register file
- `assemble(String)` — Parse MIPS assembly text → instructions

**Supported Instructions:**
- **R-Type**: ADD, SUB, AND, OR, SLT, SLL, SRL
- **I-Type**: LW, SW, ADDI, ORI, BEQ, BNE
- **J-Type**: J, JAL

#### 2. **ProcessorVisualizerFrame.java** (Main UI Container)
Orchestrates all visual panels and manages event flow.

**Layout:**
- **Top Row**: Control Panel | State Machine | Datapath (3 panels)
- **Bottom Row**: Register/Memory | Execution Log (2 panels)

**Key Responsibilities:**
- Initialize MIPSProcessor and all visualization panels
- Handle menu actions (File, Run, Help)
- Keyboard shortcuts: F5 (Reset), F7 (Step Cycle), F8 (Step Instruction)
- Coordinate refresh/repaint across all panels after CPU state changes
- Load and execute user-provided assembly programs

**Key Methods:**
- `stepCycle()` — Step one cycle, refresh all panels with executed stage
- `stepInstruction()` — Step one full instruction
- `reset()` — Clear CPU state and reload default program
- `loadProgram(List<Integer>)` — Load custom assembled instructions
- `refreshAll(Stage)` — Repaint all panels, passing executed stage to status

#### 3. **DatapathPanel.java** (Datapath Visualization)
Renders a visual schematic of the MIPS datapath with wires, boxes, and control signals.

**Visual Components:**
- **Boxes**: PC, Memory, IR, MDR, Register File, ALU, ALUOut, Data Memory, A/B latches
- **Wires**: Connections between components (drawn with glow effect for visibility)
- **Control Signals**: Display of all control signal states (bottom of panel)

**Rendering:**
- Components are drawn first (boxes, labels, values)
- Wires are drawn on top with:
  - **6px dark outer stroke** (glow) for visibility over components
  - **3px colored inner stroke** (red when active, gray when inactive)
  - **Arrow heads** with matching glow effect
- Active wires (relevant to current stage) light up red; inactive wires are gray

**Key Methods:**
- `drawComponents()` — Render all hardware boxes with values
- `drawWires()` — Render datapath connections (active based on current stage)
- `drawControlSignals()` — Display control signal state at bottom
- `wire()`, `wireCorner()`, `drawArrowTip()` — Low-level wire rendering

#### 4. **StateMachinePanel.java** (State Diagram)
Displays the 5-stage state machine with transitions based on instruction type.

**States Shown:**
- S0: FETCH
- S1: DECODE
- S2: EXECUTE
- S3/S4: MEMORY_ACCESS
- S5/S6: WRITE_BACK

**Features:**
- Circle nodes for each state (active state highlighted in yellow)
- Arrows showing transitions
- Context-aware transitions (e.g., JUMP goes directly from DECODE to FETCH)

#### 5. **RegisterMemoryPanel.java** (Register & Memory Tables)
Two-column view showing register file and data memory.

**Registers Table:**
- Shows selected important registers (zero, t0-t9, s0-s7, sp, fp, ra)
- Shows any non-zero register
- Columns: Register name, Number, Hex value, Decimal value

**Memory Table:**
- Shows all data memory entries (address-keyed)
- Columns: Address (hex), Data (hex), Data (decimal)

**Status Bar:**
- Shows current stage (e.g., "S2: EXECUTE (ALU)")
- Shows cycle counter
- Shows current instruction mnemonic

**Updates:** Refresh after each cycle to reflect register/memory changes

#### 6. **ControlPanel.java** (User Controls)
Provides buttons and program input for simulation control.

**Controls:**
- **Step Cycle** button — Execute one cycle
- **Step Instruction** button — Execute one full instruction
- **Start/Stop** button — Auto-step cycles at configurable rate
- **Reset** button — Clear CPU and reload default program
- **Program Loader** — Text area to paste assembly instructions

**Features:**
- Parse assembly text and validate
- Load custom programs into processor memory
- Visual feedback on button states

#### 7. **LogPanel.java** (Execution Trace)
Scrollable text log showing execution history.

**Logs:**
- Cycle-by-stage trace (e.g., "Cycle 1: FETCH → PC=0x00400000 IR=0x8C080000")
- Detailed operation output from each stage
- Program load information

---

## How It Works

### Execution Flow (Single Cycle)

1. **User clicks "Step Cycle"**
   - `ProcessorVisualizerFrame.stepCycle()` called
   - Captures current stage (before step)

2. **CPU executes one stage**
   - `MIPSProcessor.stepCycle()` switches on current stage
   - Appropriate stage handler runs (doFetch/doDecode/doExecute/etc.)
   - CPU state updated (registers, PC, ALUOut, etc.)
   - Log message generated

3. **UI refreshes**
   - `refreshAll(previousStage)` called
   - Datapath repaints (components with new values, wires based on new stage)
   - State machine updates (active state highlighted)
   - Register/Memory panel updates with new values
   - Status bar shows the stage that just executed + cycle counter

### Instruction Flow (Full Instruction)

Repeated `stepCycle()` calls until the instruction completes (usually 5 stages).

### Multi-Cycle Datapath Execution Details

#### **FETCH Stage**
- **Control**: IorD=0, MemRead=1, IRWrite=1, PCWrite=1, ALUSrcB=01, ALUOp=00
- **Operation**: 
  - `IR ← Memory[PC]`
  - `ALUOut ← PC + 4`
  - `PC ← ALUOut`
- **Duration**: 1 cycle
- **Next Stage**: DECODE

#### **DECODE Stage**
- **Control**: MemRead=1 (prefetch for next instruction)
- **Operation**:
  - Read register file: `A ← Reg[rs]`, `B ← Reg[rt]`
  - Sign-extend immediate: `signExtImm ← (short)imm`
  - Precompute branch target: `ALUOut ← PC + (signExtImm << 2)`
  - Classify instruction (R/I/J/Branch/Load/Store/etc.)
- **Duration**: 1 cycle
- **Next Stage**: Depends on instruction type
  - JUMP → directly to FETCH (doJump sets PC before returning)
  - Others → EXECUTE

#### **EXECUTE Stage**
- **Control**: ALUSrcA=1, varies ALUSrcB/ALUOp based on instruction type
- **Operation**:
  - R-Type: `ALUOut ← A op B` (ADD, SUB, AND, OR, SLT, etc.)
  - Load/Store: `ALUOut ← A + signExtImm` (address computation)
  - Branch: `ALUOut` remains as precomputed branch target; comparison computed but not stored
- **Duration**: 1 cycle
- **Next Stage**: 
  - Load/Store → MEMORY_ACCESS
  - Branch → FETCH (if branch taken, PC ← ALUOut)
  - R-Type/ADDI → WRITE_BACK

#### **MEMORY_ACCESS Stage**
- **Control**: IorD=1, MemRead/MemWrite based on instruction
- **Operation**:
  - Load: `MDR ← Memory[ALUOut]`
  - Store: `Memory[ALUOut] ← B`
- **Duration**: 1 cycle
- **Next Stage**: 
  - Load → WRITE_BACK
  - Store → FETCH (instruction complete)

#### **WRITE_BACK Stage**
- **Control**: RegWrite=1, MemtoReg based on instruction
- **Operation**:
  - Load: `Reg[rt] ← MDR`
  - ALU: `Reg[rd/rt] ← ALUOut`
- **Duration**: 1 cycle
- **Next Stage**: FETCH (next instruction)

---

## Key Features

### 1. Cycle-Accurate Simulation
- Follows Patterson & Hennessy multi-cycle MIPS architecture exactly
- Each stage takes 1 cycle; instructions take 3-5 cycles depending on type

### 2. Real-Time Visualization
- **Datapath diagram** shows active wires (lit up in red) corresponding to current stage
- **State machine** highlights current state
- **Register/Memory tables** update to show current values
- **Control signals** displayed at bottom of datapath

### 3. Assembly Support
- Built-in assembler: convert MIPS assembly text → binary instructions
- Supports labels and relative branching
- Default program included (sample Load/Add/Store/Branch sequence)

### 4. Interactive Controls
- Step by cycle or by instruction
- Start/Stop auto-execution
- Reset to initial state
- Load custom programs
- Keyboard shortcuts (F5, F7, F8)

### 5. Execution Log
- Trace of all operations performed
- Cycle-by-stage breakdown
- Program load information

---

## Recent Fixes (Latest Release)

### 1. Wire Visibility Fix
**Problem**: Wires disappeared behind component boxes, making datapath hard to follow.

**Solution**: 
- Reordered paint order: components drawn first, wires on top
- Enhanced wire rendering with dual-stroke technique:
  - **Outer glow**: 6px dark stroke (`Color(8, 10, 16, 200)`) for contrast
  - **Inner wire**: 3px colored stroke (red when active, gray when inactive)
- Arrow heads now match the glow effect
- Result: Wires are always clearly visible, even at crossings

### 2. Branch Instruction Fix
**Problem**: Branch target was being overwritten during EXECUTE stage, breaking BEQ/BNE.

**Solution**:
- Precompute branch target in DECODE stage: `ALUOut ← PC + (signExtImm << 2)`
- In EXECUTE: Skip ALUOut computation for branches; only compute comparison (A - B)
- In nextAfterExecute: Use precomputed ALUOut when branch is taken
- Result: BEQ/BNE instructions now work correctly; PC jumps to target when condition is true

### 3. Register/Memory State Display
**Problem**: Status bar always showed next stage, not the stage that just executed.

**Solution**:
- Added overload: `refresh(Stage displayStage)` to RegisterMemoryPanel
- ProcessorVisualizerFrame passes the executed stage after stepCycle()
- Result: Status bar and register/memory values accurately reflect the executed stage/cycle

---

## Build & Run Instructions

### Build (Windows)
```batch
cd d:\Study\CA\MIPSVisualizer_Full
.\run.bat
```

Or manually:
```batch
cd d:\Study\CA\MIPSVisualizer_Full
mkdir out
javac -d out/ src\visualizer\*.java
java -cp out visualizer.Main
```

### Build (Linux/Mac)
```bash
cd MIPSVisualizer_Full
bash build.sh
java -jar MIPSVisualizer.jar
```

### Run JAR (if built)
```bash
java -jar MIPSVisualizer.jar
```

---

## Usage Guide

### Basic Workflow

1. **Launch** the visualizer → Shows default LW/ADD/SW/BEQ program
2. **Press F7** (Step Cycle) repeatedly to watch:
   - Datapath wires light up based on current stage
   - Register/Memory values update
   - State machine transitions
   - Execution log populated
3. **Press F8** (Step Instruction) to skip through full instructions faster
4. **Press F5** (Reset) to clear and restart

### Loading Custom Programs

1. Open "Control Panel" (left panel)
2. Paste MIPS assembly in the text area
3. Click "Load Program"
4. Step through execution

### Example Assembly
```
LW $t0, 0($s0)
ADD $t2, $t0, $t1
SW $t2, 0($s2)
BEQ $t0, $t1, 2
J 0x00400020
```

---

## File-by-File Breakdown

| File | Lines | Purpose |
|------|-------|---------|
| **Main.java** | ~15 | Entry point; initializes UI on Swing EDT |
| **MIPSProcessor.java** | ~600 | CPU simulation engine; all stage logic & instruction execution |
| **ProcessorVisualizerFrame.java** | ~180 | Main frame; panels layout & event coordination |
| **DatapathPanel.java** | ~380 | Datapath visualization; wires & component rendering |
| **StateMachinePanel.java** | ~150 | State diagram rendering |
| **RegisterMemoryPanel.java** | ~180 | Register file & memory tables |
| **ControlPanel.java** | ~200 | User controls (buttons, program loader) |
| **LogPanel.java** | ~100 | Execution trace log |

**Total**: ~1,800 lines of Java code

---

## Limitations & Future Work

### Current Limitations
1. Only single-threaded execution (no pipelining)
2. No cache simulation
3. No exception/interrupt handling
4. Limited instruction set (no floating-point, no conditional moves, etc.)
5. No external I/O support

### Potential Enhancements
1. Add pipelined execution mode (show overlapping stages)
2. Implement hazard detection & forwarding
3. Add cache hierarchy simulation
4. Extend instruction set (FP operations, syscalls)
5. Export execution traces to CSV/JSON
6. Breakpoint support
7. Performance metrics (CPI, stall cycles, etc.)

---

## Technical Notes

### Why Multi-Cycle?
Multi-cycle architecture simplifies understanding compared to pipelined designs:
- Each stage is independent and clear
- No hazard complexity (no overlapping stages)
- Ideal for teaching CPU fundamentals

### Wire Rendering Algorithm
```java
// Draw wires twice (layered approach)
Stroke thick = 6px;        // Outer
Stroke thin = 3px;         // Inner

g2.setColor(DARK_GLOW);     // Color outer layer
g2.setStroke(thick);
g2.drawLine(x1, y1, x2, y2); // Draw outer

g2.setColor(WIRE_COLOR);    // Color inner layer
g2.setStroke(thin);
g2.drawLine(x1, y1, x2, y2); // Draw inner (same path)
```

### Branch Target Computation
```java
// DECODE stage: Precompute all possible targets
ALUOut = PC + (signExtImm << 2);  // Branch target

// EXECUTE stage: Just decide if taken
if (taken) PC = (int) ALUOut;     // Jump if condition true
```

---

## Testing Checklist

- [ ] FETCH stage: IR loads, PC increments
- [ ] DECODE stage: Registers read, instruction classified
- [ ] R-Type ADD: Two source registers added, result in destination
- [ ] LW (Load Word): Memory read into register via MDR
- [ ] SW (Store Word): Register written to memory
- [ ] BEQ (Branch Equal): Takes branch if rs == rt, else continues
- [ ] J (Jump): PC jumps to target immediately
- [ ] Wires visible on all connections (no hidden behind boxes)
- [ ] Register/Memory panel shows correct values per cycle
- [ ] Log shows accurate execution trace

---

## Contact & Support

For questions or bug reports, refer to the README.md or review the source code comments (extensive inline documentation provided).

**Project Version**: 1.2 (with wire visibility and branch/jump fixes)  
**Last Updated**: May 19, 2026  
**Platform**: Windows/Linux/Mac (Java 11+)
