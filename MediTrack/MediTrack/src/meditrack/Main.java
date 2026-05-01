package meditrack;

import meditrack.ui.MediTrackSystem;

/**
 * Application entry point for MediTrack.
 * The data directory ("data") is passed to MediTrackSystem,
 * which creates it if it does not exist and stores meditrack.ser inside it.
 */
public class Main {

    public static void main(String[] args) {
        // "data" folder sits alongside the compiled .class files / jar.
        // Mirrors C# Program.cs passing the data directory to MediTrackSystem.
        String dataDir = "data";
        new MediTrackSystem(dataDir).run();
    }
}