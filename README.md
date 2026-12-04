# OnlineBankingSystem - No Database Version

A simple Java Servlet/JSP banking **simulation** that uses in-memory Java collections. No MySQL, JDBC, or database setup is required.

## Requirements
- JDK 11+
- Maven
- Apache Tomcat 9

## Run
1. Extract this ZIP.
2. Open the folder in Eclipse/IntelliJ or a terminal.
3. Run `mvn clean package`.
4. Copy `target/OnlineBankingSystem.war` to Tomcat 9 `webapps`.
5. Start Tomcat and open `http://localhost:8080/OnlineBankingSystem/`.
6. Register two demo accounts to test transfers.

## Important
- Every newly registered demo account starts with ₹1000.
- Data is stored only in server memory and is lost when Tomcat restarts.
- This is for learning only, not real banking. Passwords are kept in memory as plain text in this intentionally simplified demo. Do not use real passwords or real financial information.
