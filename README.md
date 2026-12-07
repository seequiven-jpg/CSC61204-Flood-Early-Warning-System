# Flood Early Warning System
Prerequisite 
Before running the project, make sure following tools and requirement are available:
- Java 26
- Build tool: Intellij IDEA
- Display: A graphical environment is required to run the Swing and JavaFX interface as well as UI flows. Headless environment are not supported.

# Running the Application (Main)
Using Intellij IDEA
1. Open the project in Intellij IDEA and wait for Maven dependencies to finish syncing.
2. Locate and open Main.java under src/main/java.
3. Right click Main.java and select Run 'Main.main()'.
4. Login- Create a new Account first before logging into system
5. Flood Water Levels- Automatically see the flood levels of different districts
6. Evacuation Center- Choose a District and it will automatically show all evacuation centers along with occupancy amount
7. Notification- Select a districts and insert value to receive danger notifications

# Running Tests
Option 1
1. In the project panel on the left, click src -> test -> java.
2. Right click java test folder and select Run 'Tests in 'java''.

Option 2
1. In the Maven panel on the right, click Maven -> Lifecycle -> test.
2. Right click test and click "Run Maven Build".
