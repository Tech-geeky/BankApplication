package com.project.driverdrowsiness.teamM;

import org.opencv.core.*;
import org.opencv.objdetect.CascadeClassifier;
import org.opencv.videoio.VideoCapture;
import org.opencv.videoio.Videoio; // ADDED: Required for CAP_PROP_* constants
import org.opencv.imgproc.Imgproc;
import org.opencv.highgui.HighGui;

import javax.sound.sampled.*;
import java.io.File;
import java.io.IOException;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class driverdrowsiness {

    // JDBC variables
    static final String JDBC_URL = "jdbc:mysql://localhost:3306/drowsiness_db";
    static final String DB_USER = "root";
    static final String DB_PASS = "sairamin"; // **CHANGE THIS**
    
    // --- STATIC INITIALIZER ---
    static {
        try {
            System.loadLibrary(Core.NATIVE_LIBRARY_NAME);
        } catch (UnsatisfiedLinkError e) {
            System.err.println("Native OpenCV library failed to load.\n" + e);
            System.exit(1);
        }
    }
    
    public static void main(String[] args) {
    	
    	// Ensure these files are in the specified path!
    	
    	CascadeClassifier faceCascade = new CascadeClassifier("C:\\Users\\ADMIN\\teamM\\resources\\haarcascade_frontalface_alt.xml");
        CascadeClassifier lefteyeCascade = new CascadeClassifier("C:\\Users\\ADMIN\\teamM\\resources\\haarcascade_lefteye_2splits.xml");
        CascadeClassifier rightEyeCascade = new CascadeClassifier("C:\\Users\\ADMIN\\teamM\\resources\\haarcascade_righteye_2splits.xml");

        if (faceCascade.empty() || lefteyeCascade.empty() || rightEyeCascade.empty()) {
            System.err.println("FATAL ERROR: Cascade files failed to load. Check file paths and existence!");
            return;
        }

        VideoCapture capture = new VideoCapture(0);
        
        // --- NEW FIX: Set Camera Resolution (Standard 640x480) ---
        // This provides a consistent image quality, which improves cascade detection.
        capture.set(Videoio.CAP_PROP_FRAME_WIDTH, 640); // FIXED: Changed HighGui to Videoio
        capture.set(Videoio.CAP_PROP_FRAME_HEIGHT, 480); // FIXED: Changed HighGui to Videoio
        
        if (!capture.isOpened()) {
            System.out.println("Error: Cannot open camera! Is it in use by another app?");
            return;
        }

        Mat frame = new Mat();
        Mat grayFrame = new Mat();
        int closedEyeFrames = 0;
        
        // Threshold remains at 60 frames (~2 seconds)
        int frameThreshold = 60; 

        while (true) {
            if (!capture.read(frame)) {
                System.out.println("Cannot read frame!");
                break;
            }

            // GRASCALE CONVERSION
            Imgproc.cvtColor(frame, grayFrame, Imgproc.COLOR_BGR2GRAY);
            Imgproc.equalizeHist(grayFrame, grayFrame); // Improves contrast and detection

            MatOfRect faces = new MatOfRect();
            // Detect faces on the grayscale image
            faceCascade.detectMultiScale(grayFrame, faces, 1.1, 2, 0, new Size(50, 50), new Size(400, 400));

            boolean eyesDetected = false;

            for (Rect face : faces.toArray()) {
                // Draw face rectangle on the COLOR frame
                Imgproc.rectangle(frame, new Point(face.x, face.y),
                        new Point(face.x + face.width, face.y + face.height),
                        new Scalar(0, 255, 0), 2);

                // Define a generous and robust Eye Region (ROI)
                // Use top 50% of the face, starting 5% down to exclude hair/forehead
                int eyeAreaHeight = (int) (face.height * 0.50);
                int eyeAreaY = (int) (face.height * 0.05); 
                
                // Get the sub-matrix for the face area in grayscale
                Mat faceROI_gray = grayFrame.submat(face);
                
                // --- 1. Define and search the Left Eye Region (Top-Left Quarter) ---
                Rect leftEyeROI_Rect = new Rect(0, eyeAreaY, face.width / 2, eyeAreaHeight - eyeAreaY);
                Mat leftEyeArea = faceROI_gray.submat(leftEyeROI_Rect);
                MatOfRect leftEyes = new MatOfRect();
                // *** CRITICAL FIX: Stricter Detection Parameters to reduce false positives ***
                // scaleFactor 1.03 (check more scales), minNeighbors 4 (higher confidence required)
                lefteyeCascade.detectMultiScale(leftEyeArea, leftEyes, 1.03, 4, 0, 
                                                new Size(15, 15), new Size(50, 50));

                // --- 2. Define and search the Right Eye Region (Top-Right Quarter) ---
                Rect rightEyeROI_Rect = new Rect(face.width / 2, eyeAreaY, face.width / 2, eyeAreaHeight - eyeAreaY);
                Mat rightEyeArea = faceROI_gray.submat(rightEyeROI_Rect);
                MatOfRect rightEyes = new MatOfRect();
                // *** CRITICAL FIX: Stricter Detection Parameters to reduce false positives ***
                rightEyeCascade.detectMultiScale(rightEyeArea, rightEyes, 1.03, 4, 0, 
                                                 new Size(15, 15), new Size(50, 50));
                
                // Drowsiness Logic: If EYES ARE DETECTED, then the user is ALERT
                if (leftEyes.toArray().length > 0 || rightEyes.toArray().length > 0) {
                    eyesDetected = true;
                    
                    // Draw circles for detected eyes on the COLOR frame
                    for (Rect eye : leftEyes.toArray()) {
                        Point eyeCenter = new Point(face.x + eye.x + eye.width / 2, 
                                                    face.y + eye.y + eye.height / 2);
                        Imgproc.circle(frame, eyeCenter, 5, new Scalar(255, 0, 0), -1);
                    }
                    for (Rect eye : rightEyes.toArray()) {
                        Point eyeCenter = new Point(face.x + face.width/2 + eye.x + eye.width / 2, 
                                                    face.y + eye.y + eye.height / 2);
                        Imgproc.circle(frame, eyeCenter, 5, new Scalar(255, 0, 0), -1);
                    }
                }
            } // end of face loop

            // Alerting Logic: If EYES ARE NOT DETECTED, assume DROWSY
            if (!eyesDetected) {
                closedEyeFrames++;
                Imgproc.putText(frame, "STATUS: DROWSY!", new Point(10, 30), 
                                Imgproc.FONT_HERSHEY_DUPLEX, 1.0, new Scalar(0, 0, 255), 2);
                
                if (closedEyeFrames > frameThreshold) {
                    System.out.println("[ALERT] Drowsiness Detected!");
                    playBeep();
                    logToDatabase(); 
                    closedEyeFrames = 0; // Reset after alert
                }
            } else {
                closedEyeFrames = 0; // Reset when eyes are open (detected)
                Imgproc.putText(frame, "STATUS: ALERT", new Point(10, 30), 
                                Imgproc.FONT_HERSHEY_DUPLEX, 1.0, new Scalar(0, 255, 0), 2);
            }

            HighGui.imshow("Driver Drowsiness Detection", frame);

            if (HighGui.waitKey(20) == 27) { // ESC to quit
                break;
            }
        }

        capture.release();
        HighGui.destroyAllWindows();
    }

    public static void playBeep() {
        try {
            File soundFile = new File("C:\\Users\\ADMIN\\teamM\\alert.wav"); 
            AudioInputStream audioIn = AudioSystem.getAudioInputStream(soundFile);
            Clip clip = AudioSystem.getClip();
            clip.open(audioIn);
            clip.start();
        } catch (UnsupportedAudioFileException | IOException | LineUnavailableException e) {
            System.err.println("Error playing alert sound: " + e.getMessage());
        }
    }

    public static void logToDatabase() {
        try (Connection conn = DriverManager.getConnection(JDBC_URL, DB_USER, DB_PASS)) {
            String insertQuery = "INSERT INTO alert_log (alert_time) VALUES (?)";
            try (PreparedStatement stmt = conn.prepareStatement(insertQuery)) {
                stmt.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
                stmt.executeUpdate();
                System.out.println("Logged alert to database at " +
                        LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            }
        } catch (SQLException e) {
            System.err.println("Database logging failed: " + e.getMessage());
        }
    }
}
