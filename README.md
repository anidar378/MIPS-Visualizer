# MIPS Multi-Cycle Processor State Machine Visualizer
## Java Swing Application

### Requirements
- Java 11 or newer (OpenJDK or Oracle JDK)

### Run (prebuilt JAR)
```
java -jar MIPSVisualizer.jar
```
On Windows, double-click `run.bat`

### Build from source
```bash
chmod +x build.sh && ./build.sh
```

### Features
1. **Control Panel** – Code editor with built-in MIPS assembler, Load/Start/Step/Reset buttons, simulation speed slider
2. **State Machine Diagram** – Animated FSM showing all 9 states (FETCH → DECODE → EXECUTE → MEM → WB), active state highlighted in yellow
3. **Multi-Cycle Datapath** – Live datapath with PC, IR, MDR, Register File, ALU, ALUOut, Data Memory, A/B latches; active wires glow red; active components highlighted
4. **Register & Memory View** – Full register file and data memory contents, updated every cycle
5. **Execution Log** – Colour-coded per-stage log of every cycle's activity

### Supported Instructions
- R-type: ADD, SUB, AND, OR, SLT, SLL, SRL
- I-type: LW, SW, ADDI, ORI, BEQ, BNE
- J-type: J, JAL

### MIPS Assembly Syntax
```mips
# Comments with #
LW  $t0, 0($s0)
ADD $t2, $t0, $t1
SW  $t2, 4($s2)
BEQ $t0, $t1, myLabel
myLabel:
  ADD $t5, $zero, $zero
J   myLabel
```

### Keyboard Shortcuts
- F5 — Reset
- F7 — Step one clock cycle
- F8 — Step one full instruction (all its cycles)
