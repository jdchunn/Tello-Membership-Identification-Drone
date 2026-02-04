package tello;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;

import tellolib.drone.TelloDrone;

/**
 * DroneSimulation provides a real-time visual representation of the drone's position and orientation.
 * It displays a top-down view of the drone's flight area with the drone represented as a shape
 * that moves according to the drone's actual position data.
 */
public class DroneSimulation extends JPanel {
    private TelloDrone drone;
    private Timer updateTimer;

    // These track the drone's position in our simulation
    private int droneX;
    private int droneY;
    private int droneAltitude = 0;
    private int droneHeading = 0;

    // Movement history for path tracing
    private static final int MAX_PATH_POINTS = 100;
    private Point[] pathPoints = new Point[MAX_PATH_POINTS];
    private int pathIndex = 0;
    private boolean pathInitialized = false;

    // Simulation area dimensions and grid cell size
    private final int GRID_SIZE = 50; // Grid cell size in pixels
    private final Color GRID_COLOR = new Color(220, 220, 220);
    private final Color DRONE_COLOR = new Color(255, 100, 100);
    private final Color PATH_COLOR = new Color(100, 100, 255, 128);

    // Virtual room boundaries (in cm)
    private final int ROOM_WIDTH = 500;
    private final int ROOM_HEIGHT = 500;

    // Scaling factor: pixels per cm
    private final double SCALE_FACTOR = 3.0;

    // Position offset tracking
    private double offsetX = 0;
    private double offsetY = 0;
    private boolean firstPositionUpdate = true;

    /**
     * Creates a new drone simulation panel.
     */
    public DroneSimulation() {
        this.drone = TelloDrone.getInstance();
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(600, 600));

        // Initialize the drone position to the center of the panel
        // This will be properly set in componentResized or on first paint
        droneX = 300;
        droneY = 300;

        // Start the update timer (updates 10 times per second)
        updateTimer = new Timer(100, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                updateDronePosition();
                repaint();
            }
        });
        updateTimer.start();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        // Center the drone once we know our actual size
        droneX = getWidth() / 2;
        droneY = getHeight() / 2;

        // Initialize path array with the starting position
        for (int i = 0; i < MAX_PATH_POINTS; i++) {
            pathPoints[i] = new Point(droneX, droneY);
        }
        pathInitialized = true;
    }

    /**
     * Updates the drone's position in the simulation based on real drone data.
     */
    private void updateDronePosition() {
        if (drone != null && drone.isConnected()) {
            // Get latest drone data
            droneAltitude = drone.getHeight();
            droneHeading = drone.getHeading();

            // Only update path and position if we have a valid display position
            if (pathInitialized) {
                // Update position based on velocity (if status monitoring is enabled)
                if (drone.getVelocity() != null) {
                    double[] velocity = drone.getVelocity();

                    // Track velocity changes to update the drone's position
                    // Note: X-axis is left/right, Y-axis is forward/backward in drone coordinates
                    // But in screen coordinates, Y is inverted

                    // Scale velocity to pixel movement (velocity is in cm/s, we update every 0.1s)
                    // Using a larger multiplier to make movement more visible
                    double deltaX = velocity[0] * SCALE_FACTOR * 0.1 * 3.0;
                    double deltaY = -velocity[1] * SCALE_FACTOR * 0.1 * 3.0; // Negative because screen Y is inverted

                    // Update offsets (accumulate movement)
                    offsetX += deltaX;
                    offsetY += deltaY;

                    // Update drone position
                    droneX = getWidth() / 2 + (int)offsetX;
                    droneY = getHeight() / 2 + (int)offsetY;

                    // Record path point
                    pathPoints[pathIndex] = new Point(droneX, droneY);
                    pathIndex = (pathIndex + 1) % MAX_PATH_POINTS;
                }
            }
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;

        // If first paint and we don't know our size yet, initialize drone position
        if (!pathInitialized && getWidth() > 0 && getHeight() > 0) {
            droneX = getWidth() / 2;
            droneY = getHeight() / 2;

            // Initialize path array with the starting position
            for (int i = 0; i < MAX_PATH_POINTS; i++) {
                pathPoints[i] = new Point(droneX, droneY);
            }
            pathInitialized = true;
        }

        // Enable anti-aliasing for smoother graphics
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Draw grid
        drawGrid(g2d);

        // Draw room boundary
        int roomWidthPx = (int)(ROOM_WIDTH * SCALE_FACTOR);
        int roomHeightPx = (int)(ROOM_HEIGHT * SCALE_FACTOR);
        int roomX = (getWidth() - roomWidthPx) / 2;
        int roomY = (getHeight() - roomHeightPx) / 2;

        g2d.setColor(new Color(0, 0, 0, 64));
        g2d.drawRect(roomX, roomY, roomWidthPx, roomHeightPx);

        // Draw drone's flight path
        drawPath(g2d);

        // Draw drone
        drawDrone(g2d);

        // Draw telemetry data
        drawTelemetry(g2d);
    }

    /**
     * Draws the grid pattern in the simulation area.
     */
    private void drawGrid(Graphics2D g2d) {
        g2d.setColor(GRID_COLOR);

        // Center the grid on the panel
        int offsetX = getWidth() / 2 % GRID_SIZE;
        int offsetY = getHeight() / 2 % GRID_SIZE;

        // Draw vertical grid lines
        for (int x = offsetX; x < getWidth(); x += GRID_SIZE) {
            g2d.drawLine(x, 0, x, getHeight());
        }

        // Draw horizontal grid lines
        for (int y = offsetY; y < getHeight(); y += GRID_SIZE) {
            g2d.drawLine(0, y, getWidth(), y);
        }

        // Draw the center crosshair
        g2d.setColor(new Color(200, 0, 0, 128));
        g2d.drawLine(getWidth()/2 - 10, getHeight()/2, getWidth()/2 + 10, getHeight()/2);
        g2d.drawLine(getWidth()/2, getHeight()/2 - 10, getWidth()/2, getHeight()/2 + 10);
    }

    /**
     * Draws the drone's flight path.
     */
    private void drawPath(Graphics2D g2d) {
        g2d.setColor(PATH_COLOR);
        g2d.setStroke(new BasicStroke(2));

        // Draw lines connecting path points
        Point prevPoint = pathPoints[pathIndex];
        for (int i = 1; i < MAX_PATH_POINTS; i++) {
            int idx = (pathIndex + i) % MAX_PATH_POINTS;
            Point currPoint = pathPoints[idx];

            // Only draw if points are different (avoid drawing dots)
            if (prevPoint.x != currPoint.x || prevPoint.y != currPoint.y) {
                g2d.drawLine(prevPoint.x, prevPoint.y, currPoint.x, currPoint.y);
            }
            prevPoint = currPoint;
        }
    }

    /**
     * Draws the drone icon with correct orientation.
     */
    private void drawDrone(Graphics2D g2d) {
        // Save the original transform
        AffineTransform originalTransform = g2d.getTransform();

        // Translate to drone position
        g2d.translate(droneX, droneY);

        // Rotate according to heading
        g2d.rotate(Math.toRadians(droneHeading));

        // Scale based on altitude (higher altitude = larger icon)
        double sizeScale = 1.0 + (droneAltitude / 200.0);
        int droneSize = (int)(20 * sizeScale);

        // Draw drone body
        g2d.setColor(DRONE_COLOR);
        g2d.fillRect(-droneSize/2, -droneSize/2, droneSize, droneSize);

        // Draw drone arms
        g2d.setColor(Color.DARK_GRAY);
        g2d.drawLine(-droneSize/2, -droneSize/2, -droneSize, -droneSize); // Front-left arm
        g2d.drawLine(droneSize/2, -droneSize/2, droneSize, -droneSize);   // Front-right arm
        g2d.drawLine(-droneSize/2, droneSize/2, -droneSize, droneSize);   // Back-left arm
        g2d.drawLine(droneSize/2, droneSize/2, droneSize, droneSize);     // Back-right arm

        // Draw propellers
        g2d.setColor(Color.LIGHT_GRAY);
        g2d.fillOval(-droneSize-5, -droneSize-5, 10, 10); // Front-left propeller
        g2d.fillOval(droneSize-5, -droneSize-5, 10, 10);  // Front-right propeller
        g2d.fillOval(-droneSize-5, droneSize-5, 10, 10);  // Back-left propeller
        g2d.fillOval(droneSize-5, droneSize-5, 10, 10);   // Back-right propeller

        // Draw direction indicator (forward direction)
        g2d.setColor(Color.GREEN);
        g2d.setStroke(new BasicStroke(2));
        g2d.drawLine(0, 0, 0, -droneSize-10);

        // Restore the original transform
        g2d.setTransform(originalTransform);
    }

    /**
     * Draws telemetry data on the simulation display.
     */
    private void drawTelemetry(Graphics2D g2d) {
        g2d.setColor(Color.BLACK);
        g2d.setFont(new Font("Arial", Font.BOLD, 14));

        int y = 20;
        int x = 10;

        g2d.drawString("Simulation Status", x, y);
        y += 20;

        g2d.setFont(new Font("Arial", Font.PLAIN, 12));

        if (drone != null && drone.isConnected()) {
            g2d.drawString("Connection: Connected", x, y);
            y += 15;
            g2d.drawString("Battery: " + drone.getBattery() + "%", x, y);
            y += 15;
            g2d.drawString("Altitude: " + droneAltitude + " cm", x, y);
            y += 15;
            g2d.drawString("Heading: " + droneHeading + "°", x, y);
            y += 15;
            g2d.drawString("Position: (" + (int)offsetX + ", " + (int)offsetY + ") px from center", x, y);

            // Display velocity if available
            if (drone.getVelocity() != null) {
                y += 15;
                double[] velocity = drone.getVelocity();
                g2d.drawString(String.format("Velocity: [%.1f, %.1f, %.1f] cm/s",
                        velocity[0], velocity[1], velocity[2]), x, y);
            }
        } else {
            g2d.drawString("Connection: Disconnected", x, y);
        }
    }

    /**
     * Stops the update timer when the simulation is no longer needed.
     */
    public void stopSimulation() {
        if (updateTimer != null) {
            updateTimer.stop();
        }
    }

    /**
     * Resets the drone position to the center and clears the path.
     */
    public void resetPosition() {
        offsetX = 0;
        offsetY = 0;
        droneX = getWidth() / 2;
        droneY = getHeight() / 2;

        // Reset path
        for (int i = 0; i < MAX_PATH_POINTS; i++) {
            pathPoints[i] = new Point(droneX, droneY);
        }
        pathIndex = 0;
    }
}