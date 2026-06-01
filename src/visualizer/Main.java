package visualizer;

import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {}
            ProcessorVisualizerFrame frame = new ProcessorVisualizerFrame();
            frame.setVisible(true);
        });
    }
}
