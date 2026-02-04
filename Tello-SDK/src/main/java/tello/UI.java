package tello;
import org.opencv.core.Mat;
import org.opencv.core.MatOfPoint;
import org.opencv.core.Rect;
import org.opencv.core.Scalar;
import tellolib.camera.FaceDetection;
import tellolib.camera.TelloCamera;
import tellolib.camera.TelloCameraInterface;

import javax.swing.*;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.function.Supplier;

import static javax.swing.WindowConstants.EXIT_ON_CLOSE;


//DroneSimulation droneSimulation; // Added DroneSimulation reference

public class UI {

// create the ui for users to interact
    //call on the sentery mode to start

    //ui will include: check in button, console log, simulation, and the camera feed?
    DroneSimulation droneSimulation; // Added DroneSimulation reference

    JFrame mainFrame;
    JPanel mainPanel = new JPanel();
    JTextPane consolelabel;

    public UI() {
        mainFrame = new JFrame();
    }

    public void start(){
        //setting up main frame//
        mainFrame.setTitle("Drone UI");
        mainFrame.setExtendedState(JFrame.MAXIMIZED_BOTH);
        mainFrame.setLocationRelativeTo(null);
        mainFrame.setDefaultCloseOperation(EXIT_ON_CLOSE);
        mainFrame.setVisible(true);
        mainPanel.setOpaque(true);
        mainPanel.setLayout(null);
        System.out.println(mainFrame.getHeight()/2+75);


        createSimulationPanel(); //simulation panel

        createCheckInPanel(); //check in panel

        createConsolePanel(); //console panel

        createCameraPanel(); //camera panel

        mainFrame.add(mainPanel);

        mainFrame.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent windowEvent) {
                if (droneSimulation != null) {
                    droneSimulation.stopSimulation();
                }
            }
        });


    }

    public void createSimulationPanel(){
        //shows a simulation of the drone running. shows where it is to the user.
        // likely calls simulation class
       // JPanel simulationPanel = new JPanel();
      //  simulationPanel.setBounds(25,25,1150,450);

//        JLabel label = new JLabel("simulation Panel");
//        simulationPanel.add(label);

        JPanel simulationPanel = new JPanel(new BorderLayout());
        simulationPanel.setBounds(25, 25, 1150, 450);

        // Create and add the drone simulation
        droneSimulation = new DroneSimulation();
        simulationPanel.add(droneSimulation, BorderLayout.CENTER);

        // Add a title label at the top
        JLabel titleLabel = new JLabel("Drone Simulation", JLabel.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 16));
        simulationPanel.add(titleLabel, BorderLayout.NORTH);


        //call on the simulation class



        mainPanel.add(simulationPanel);
    }



    public void createCheckInPanel(){
        JPanel checkInPanel = new JPanel();
        JButton checkInButton = new JButton("Check In");
        Font buttonFont = new Font("Arial", Font.BOLD, 30);  // Font: Arial, Bold, Size 20
        checkInButton.setFont(buttonFont);
        checkInButton.setVisible(true);



        checkInButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if("Check In".contentEquals(e.getActionCommand())){



                    CheckInMode.setActive(true);

                    //When this button is pressed, the drone calls on the class to stop sentry mode and
                    // fly to a designated place



                    System.out.println("test");  //just a test to see if button works
                }
            }
        });

        checkInPanel.setLayout(null);
        checkInPanel.setBounds(mainFrame.getWidth()/2 - 175, mainFrame.getHeight()/2+75 , 575, 275); //set location and size of panel
        checkInButton.setSize(checkInPanel.getWidth(),checkInPanel.getHeight()); //set size of button
        checkInPanel.setBackground(Color.pink);
        checkInPanel.add(checkInButton); //add button to panel

        mainFrame.add(checkInPanel);
    }


    public void createConsolePanel(){
        //displays the console to the user. likely will call on te console class
        // this is used to help the user understand whats going on, such as "on the way" or "check in confirmed"


        consolelabel = new JTextPane();
        consolelabel.setBounds(1200,25,275,740);
        consolelabel.setOpaque(true);
        consolelabel.setBackground(Color.gray);
        mainPanel.add(consolelabel);


        //Call on console class to display output.
        Console.initialize(consolelabel);
        Console.appendCentered("Console");
        Console.append("System is starting...");
    }


    public void createCameraPanel() {
        //displays the camera to the user so they can line themselves up in the camera.
        // likely calls on some sort of camera class
        JPanel cameraPanel = new JPanel();

        cameraPanel.setBackground(Color.green);
        cameraPanel.setBounds(25, mainFrame.getHeight() / 2 + 75, 550, 275);


        JLabel label = new JLabel("camera Panel");
        cameraPanel.add(label);

//        JLabel videoLabel = new JLabel(); // will display the frames
//        cameraPanel.add(videoLabel, BorderLayout.CENTER);
//
        TelloCamera cam = TelloCamera.getInstance();
        cam.setVideoFrameSize(550, 285);         // size of the image
//       cam.setDisplayLabel(videoLabel);         // use your label
        //cam.disableLiveWindow();                 // prevents JFrame popup
        //  cam.startVideoCapture(false);            // false = don’t create popup


        mainPanel.add(cameraPanel);

    }


}
