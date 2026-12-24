# Aarohi Hospital Diagnostics

Java 17 + MySQL + HTML/CSS/JavaScript. No browser LocalStorage or external chart library.

1. Install JDK 17+ and MySQL Server. Start MySQL on port 3306.
2. In MySQL Workbench as root, execute database/schema.sql, then database/setup-user.sql (change the example password first).
3. Open PowerShell in this project folder and run: powershell -ExecutionPolicy Bypass -File .\start.ps1
4. Enter hospital_app and the password chosen in step 2. Keep the terminal open.
5. Open http://localhost:8080/ (not Live Server or a local HTML file).
6. Add a fictional diagnostic result first, then select its patient in the hospital event form and save an event. Refresh to verify persistence.

API: GET/POST /api/results, GET/POST /api/events, GET /api/health-summary. GET /api/results?id=123 returns individual results. Outcome chart counts events, not unique patients; Saved is grouped with Success.

Backend API code is separated by responsibility:
- `backend/ResultsApi.java` - test results
- `backend/EventsApi.java` - hospital events
- `backend/HealthSummaryApi.java` - health summary
- `backend/Database.java` - database connection and initialization
- `backend/ApiSupport.java` - shared HTTP and JSON helpers

Troubleshooting: check Get-Service *mysql*, Test-NetConnection localhost -Port 3306, java -version, javac -version. Check the first exception line in the server terminal. For a different database host or port, set MYSQL_URL before running start.ps1. Existing browser LocalStorage records are not migrated. Existing MySQL records are retained. Optional seed-sample-data.sql is not automatically run.

Academic demo only. No authentication; use fictional data. Java compilation and JS syntax checked; live MySQL and browser tests not performed.
