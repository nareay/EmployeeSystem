Employee Information System - Zodiac Services Pvt Ltd

This ZIP contains a ready-to-deploy Maven webapp (WAR) for Tomcat.
Contents:
- pom.xml (Maven build)
- src/main/java/... servlets and utils
- src/main/webapp/ ... html, css, js
- WEB-INF/web.xml

Two DB options included:
- MS Access (UCanAccess) - DBUtilAccess.java and instructions
- MySQL/Postgres - DBUtilMySQL.java and SQL schema files

QR generation (ZXing) and QR scanning (html5-qrcode) demo included.

Instructions:
1. Unzip and import into your IDE (Eclipse/IntelliJ) as Maven project.
2. Update DB config in src/main/java/com/zodiac/util/DBConfig.java
3. Place Access DB if using Access or create MySQL/Postgres DB with provided schema.
4. mvn package -> deploy generated WAR to Tomcat (or run via tomcat7-maven-plugin)
