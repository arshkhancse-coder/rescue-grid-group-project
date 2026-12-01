# RescueGrid - Smart Emergency Dispatch System (Team Vibecoder #84)

Run (from this folder, PowerShell):
    javac -d out (Get-ChildItem -Recurse src -Filter *.java).FullName
    java -cp out Main

Login: admin / admin123 (full map editing)   |   dispatcher / rescue123 (emergencies only)
New accounts can be created with the Register button (stored hashed in data/users.csv).

Features: Dijkstra routing with road traffic costs, priority dispatch, fuel + refuelling,
hospital reroute when full, one thread per unit, click-to-edit map (buildings, traffic,
hospitals, units), statistics + incident history table with CSV export, file-based login.

Packages: model (Unit hierarchy, interfaces, User), exception, service (Grid, Dispatcher,
MissionWorker, Statistics, CityFactory), gui (MapPanel, MainFrame, StatsPanel/Dialog, LoginDialog),
util (FileManager, UserManager).
