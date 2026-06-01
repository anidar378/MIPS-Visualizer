#!/bin/bash
echo "=== MIPS Visualizer Build Script ==="
mkdir -p out
echo "Compiling..."
find src -name "*.java" | xargs javac -d out/
if [ $? -ne 0 ]; then echo "COMPILATION FAILED"; exit 1; fi
echo "Packaging JAR..."
cat > manifest.txt << 'MANIFEST'
Main-Class: visualizer.Main
MANIFEST
jar cfm MIPSVisualizer.jar manifest.txt -C out/ .
cp MIPSVisualizer.jar ../MIPvisualizer.jar
cp MIPSVisualizer.jar ../MIPSVisualizer.jar
echo "Done! JARs created: MIPSVisualizer_Full/MIPSVisualizer.jar and ../MIPvisualizer.jar"
echo "Run from root with: java -jar MIPvisualizer.jar"
