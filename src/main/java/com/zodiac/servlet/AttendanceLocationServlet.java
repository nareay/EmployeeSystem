package com.zodiac.servlet;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zodiac.util.DBConfig;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.*;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalTime;

@WebServlet("/api/attendance-location")
public class AttendanceLocationServlet extends HttpServlet {

    private static final double OFFICE_LAT = 12.88947;   // Chennai (example)
    private static final double OFFICE_LON = 80.06343;
    private static final double RADIUS_METERS = 100.0;

    private static class AttendanceRequest {
        public String emp_no;
        public String attendance_date;
        public String in_time;
        public String out_time;
        public double latitude;
        public double longitude;
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        ObjectMapper mapper = new ObjectMapper();
        PrintWriter out = resp.getWriter();

        try {
            AttendanceRequest payload = mapper.readValue(req.getReader(), AttendanceRequest.class);

            // ✅ GPS validation
            double distance = haversine(OFFICE_LAT, OFFICE_LON, payload.latitude, payload.longitude);
            if (distance > RADIUS_METERS) {
                resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
                out.write("{\"error\":\"Outside office location (" + distance + "m away)\"}");
                return;
            }

            try (Connection con = DBConfig.getConnection()) {
                // Check if record already exists for emp_no + date
                String checkSql = "SELECT in_time, out_time FROM attendance WHERE emp_no=? AND attendance_date=?";
                try (PreparedStatement psCheck = con.prepareStatement(checkSql)) {
                    psCheck.setString(1, payload.emp_no);
                    psCheck.setDate(2, java.sql.Date.valueOf(LocalDate.parse(payload.attendance_date)));
                    ResultSet rs = psCheck.executeQuery();

                    if (!rs.next()) {
                        // ✅ First entry → INSERT with in_time + optional out_time
                        String insertSql = "INSERT INTO attendance(emp_no, attendance_date, in_time, out_time, total_hours) VALUES (?, ?, ?, ?, ?)";
                        try (PreparedStatement ps = con.prepareStatement(insertSql)) {
                            ps.setString(1, payload.emp_no);
                            ps.setDate(2, java.sql.Date.valueOf(LocalDate.parse(payload.attendance_date)));
                            ps.setString(3, payload.in_time);
                            ps.setString(4, (payload.out_time == null || payload.out_time.isEmpty()) ? null : payload.out_time);
                            ps.setDouble(5, calculateHours(payload.in_time, payload.out_time));
                            ps.executeUpdate();
                        }
                        out.write("{\"message\":\"First attendance saved successfully (GPS validated)\"}");
                    } else {
                        // ✅ Already exists → UPDATE out_time (in_time unchanged)
                        String existingInTime = rs.getString("in_time");
                        String updateSql = "UPDATE attendance SET out_time=?, total_hours=? WHERE emp_no=? AND attendance_date=?";
                        try (PreparedStatement ps = con.prepareStatement(updateSql)) {
                            ps.setString(1, payload.out_time);
                            ps.setDouble(2, calculateHours(existingInTime, payload.out_time));
                            ps.setString(3, payload.emp_no);
                            ps.setDate(4, java.sql.Date.valueOf(LocalDate.parse(payload.attendance_date)));
                            ps.executeUpdate();
                        }
                        out.write("{\"message\":\"Out time updated successfully (GPS validated)\"}");
                    }
                }
            }

        } catch (Exception e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.write("{\"error\":\"" + e.getMessage() + "\"}");
        }
    }

    // ✅ Calculate difference between in/out times
    private double calculateHours(String inTime, String outTime) {
        if (inTime == null || outTime == null || inTime.isEmpty() || outTime.isEmpty()) return 0;
        try {
            LocalTime inT = LocalTime.parse(inTime);
            LocalTime outT = LocalTime.parse(outTime);
            long diffMinutes = java.time.Duration.between(inT, outT).toMinutes();
            if (diffMinutes < 0) diffMinutes += 24 * 60; // overnight shift
            return diffMinutes / 60.0;
        } catch (Exception e) {
            return 0;
        }
    }

    // ✅ Haversine formula → meters
    private double haversine(double lat1, double lon1, double lat2, double lon2) {
        final int EARTH_RADIUS = 6371000; // meters
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                        Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS * c;
    }
}
