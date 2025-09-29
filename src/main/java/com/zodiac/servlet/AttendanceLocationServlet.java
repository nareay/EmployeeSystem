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

@WebServlet({"/api/attendance-location", "/api/attendance-location/", "/api/attendance-location/*"})
public class AttendanceLocationServlet extends HttpServlet {

    private static final double OFFICE_LAT = 12.92007;   // 12.92007 12.88944 Chennai (example)
    private static final double OFFICE_LON = 80.06402;  //80.06402 80.06343Chennai
    private static final double RADIUS_METERS = 500;

    private static class AttendanceRequest {
        public String emp_no;
        public String attendance_date;
        public String in_time;
        public String out_time;
        public double latitude;
        public double longitude;
        public String device_number;   // ✅ new
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");

        // --- 🔑 API key check (added) ---//CORSFilter.java implemented, so disabling
        /*
        String apiKey = req.getHeader("X-API-KEY");
        if (apiKey == null || !apiKey.equals("APIKEY123456789")) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            resp.getWriter().write("{\"error\":\"Invalid API key\"}");
            return;
        }

         */
        // --- end API key check ---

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
                // Check if record already exists for emp_no + date + device_number


                // ✅ First check if the same device_number is already linked to another emp_no for this date
                String conflictSql = "SELECT emp_no FROM attendance WHERE attendance_date=? AND device_number=? AND emp_no<>?";
                try (PreparedStatement psConflict = con.prepareStatement(conflictSql)) {
                    psConflict.setDate(1, java.sql.Date.valueOf(LocalDate.parse(payload.attendance_date)));
                    psConflict.setString(2, payload.device_number);
                    psConflict.setString(3, payload.emp_no);
                    ResultSet rsConflict = psConflict.executeQuery();
                    if (rsConflict.next()) {
                        resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
                        out.write("{\"error\":\"This device is already used by another employee today. Proxy entry not allowed.\"}");
                        return;
                    }
                }


                String checkSql = "SELECT in_time, out_time FROM attendance WHERE emp_no=? AND attendance_date=? AND device_number=?";
                try (PreparedStatement psCheck = con.prepareStatement(checkSql)) {
                    psCheck.setString(1, payload.emp_no);
                    psCheck.setDate(2, java.sql.Date.valueOf(LocalDate.parse(payload.attendance_date)));
                    psCheck.setString(3, payload.device_number);
                    ResultSet rs = psCheck.executeQuery();

                    if (!rs.next()) {
                        // First entry
                        String insertSql = "INSERT INTO attendance(emp_no, attendance_date, in_time, out_time, total_hours, device_number) VALUES (?, ?, ?, ?, ?, ?)";
                        try (PreparedStatement ps = con.prepareStatement(insertSql)) {
                            ps.setString(1, payload.emp_no);
                            ps.setDate(2, java.sql.Date.valueOf(LocalDate.parse(payload.attendance_date)));
                            ps.setString(3, payload.in_time);
                            ps.setString(4, (payload.out_time == null || payload.out_time.isEmpty()) ? null : payload.out_time);
                            ps.setDouble(5, calculateHours(payload.in_time, payload.out_time));
                            ps.setString(6, payload.device_number);
                            ps.executeUpdate();
                        }
                        out.write("{\"message\":\"First attendance saved successfully (GPS + Device validated)\"}");
                    } else {
                        // Update out_time only
                        String existingInTime = rs.getString("in_time");
                        String updateSql = "UPDATE attendance SET out_time=?, total_hours=? WHERE emp_no=? AND attendance_date=? AND device_number=?";
                        try (PreparedStatement ps = con.prepareStatement(updateSql)) {
                            ps.setString(1, payload.out_time);
                            ps.setDouble(2, calculateHours(existingInTime, payload.out_time));
                            ps.setString(3, payload.emp_no);
                            ps.setDate(4, java.sql.Date.valueOf(LocalDate.parse(payload.attendance_date)));
                            ps.setString(5, payload.device_number);
                            ps.executeUpdate();
                        }
                        out.write("{\"message\":\"Out time updated successfully (GPS + Device validated)\"}");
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
