/*
 * MainFrame.java - terminal launcher for CareFlow.
 * Compile the project with this file included and run `java MainFrame` from the project root;
 * it simply hands over to the application composition root.
 */
public final class MainFrame {

    private MainFrame() {
    }

    public static void main(String[] args) {
        careflow.app.CareFlowApp.main(args);
    }
}
