package org.boda.server;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;

import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;

import java.io.*;
import java.net.InetAddress;
import java.net.UnknownHostException;

public class ServerAppInterface {

    @FXML private Label ipLabel;
    @FXML private Label portLabel;
    @FXML private Label statusLabel;
    @FXML private TextArea logArea;
    @FXML private Button startButton;
    @FXML private Button stopButton;
    @FXML private Button restartButton;

    private ConfigurableApplicationContext springContext; // Spring Boot context
    private Process serverProcess; // Optional: for external JAR
    private final String port = "8080";

    @FXML
    public void initialize() {
        try {
            ipLabel.setText(getLocalIP());
        } catch (UnknownHostException e) {
            ipLabel.setText("127.0.0.1");
        }
        portLabel.setText(port);
        updateStatus("Stopped", false);
        log("✅ GUI loaded. Click 'Start Server' to begin.");
    }

    @FXML
    private void startServer() {
        if (springContext != null) return; // Already running

        updateStatus("Starting...", false);
        log("🔄 Starting Spring Boot server...");

        // Run Spring Boot in a background thread
        Thread serverThread = new Thread(() -> {
            try {
                // Start Spring Boot
                springContext = new SpringApplication(ServerApplication.class).run();

                Platform.runLater(() -> {
                    updateStatus("Running", true);
                    log("✅ Server started on port " + port);
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    log("❌ Failed to start: " + e.getMessage());
                    updateStatus("Error", false);
                });
            }
        });
        serverThread.setDaemon(true);
        serverThread.start();
    }

    @FXML
    private void stopServer() {
        if (springContext == null) return;

        log("🛑 Stopping server...");
        Platform.runLater(() -> {
            updateStatus("Stopping...", false);
        });

        // Close Spring context
        springContext.close();
        springContext = null;

        Platform.runLater(() -> {
            updateStatus("Stopped", false);
            log("✅ Server stopped.");
        });
    }

    @FXML
    private void restartServer() {
        if (springContext != null) {
            stopServer();
        }
        startButton.fire();
    }

    private void updateStatus(String status, boolean running) {
        statusLabel.setText(status);
        statusLabel.setStyle(running ?
                "-fx-text-fill: green; -fx-font-weight: bold;" :
                "-fx-text-fill: red; -fx-font-weight: bold;");

        Platform.runLater(() -> {
            startButton.setDisable(running);
            stopButton.setDisable(!running);
            restartButton.setDisable(!running);
        });
    }

    private void logLine(String line) {
        logArea.appendText(line + "\n");
        logArea.setScrollTop(Double.MAX_VALUE);
    }

    private void log(String msg) {
        logArea.appendText("[GUI] " + msg + "\n");
    }

    private String getLocalIP() throws UnknownHostException {
        return InetAddress.getLocalHost().getHostAddress();
    }

    // ✅ Static method to allow FXMLLoader to create controller
    public static Object getController(Class<?> type) {
        try {
            return type.newInstance();
        } catch (InstantiationException | IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }
}