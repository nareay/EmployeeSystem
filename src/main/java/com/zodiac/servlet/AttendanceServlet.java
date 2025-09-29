package com.zodiac.servlet;

import com.zodiac.util.DBConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.HashMap;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.http.*;
import java.io.IOException;
import java.sql.*;   // ✅ JDBC only
import java.util.*;

import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalTime;
import java.time.Duration;
//import org.json.JSONObject;
import java.time.LocalDateTime;
import java.time.LocalDate;

public class AttendanceServlet extends HttpServlet {

    private LocalTime parseFlexibleTime(String timeStr) {
        try {
            // Try with seconds
            return LocalTime.parse(timeStr);
        } catch (Exception e) {
            try {
                // Try adding :00 seconds if only HH:mm provided
                return LocalTime.parse(timeStr + ":00");
            } catch (Exception ex) {
                throw new IllegalArgumentException("Invalid time format: " + timeStr);
            }
        }
    }
    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");

        // --- 🔑 API key check (added) ---//CORSFilter.java implemented, so disabling this
        /* String apiKey = req.getHeader("X-API-KEY");
        if (apiKey == null || !apiKey.equals("APIKEY123456789")) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            resp.getWriter().write("{\"error\":\"Invalid API key\"}");
            return;
        }

         */
        // --- end API key check ---

        String pathInfo = req.getPathInfo(); // /{emp_no}/{date} or null
        try (Connection con = DBConfig.getConnection()) {
            if (pathInfo == null || pathInfo.equals("/")) {
                // ✅ GET all attendance
                List<Map<String, Object>> list = new ArrayList<>();
                String sql = "SELECT * FROM attendance";
                try (PreparedStatement ps = con.prepareStatement(sql);
                     ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(extractAttendance(rs));
                    }
                }
                resp.getWriter().write(mapper.writeValueAsString(list));
            } else {
                // ✅ GET single record by emp_no + date
                String[] parts = pathInfo.split("/");
                if (parts.length == 3) {
                    int emp_no;
                    java.sql.Date date;
                    try {
                        emp_no = Integer.parseInt(parts[1]);
                        date = java.sql.Date.valueOf(parts[2]);
                    } catch (Exception e) {
                        resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                        resp.getWriter().write("{\"error\":\"Invalid emp_no or date format (yyyy-MM-dd)\"}");
                        return;
                    }

                    String sql = "SELECT * FROM attendance WHERE emp_no=? AND attendance_date=?";
                    try (PreparedStatement ps = con.prepareStatement(sql)) {
                        ps.setInt(1, emp_no);
                        ps.setDate(2, date);
                        ResultSet rs = ps.executeQuery();
                        if (rs.next()) {
                            resp.getWriter().write(mapper.writeValueAsString(extractAttendance(rs)));
                        } else {
                            resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                            resp.getWriter().write("{\"error\":\"Attendance not found\"}");
                        }
                    }
                } else {
                    resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    resp.getWriter().write("{\"error\":\"Invalid URL format. Use /attendance/{emp_no}/{yyyy-MM-dd}\"}");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().write("{\"error\":\"" + e.getMessage() + "\"}");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");

        // --- 🔑 API key check (added) ---//CORSFilter.java implemented, so disabling
        /*String apiKey = req.getHeader("X-API-KEY");
        if (apiKey == null || !apiKey.equals("APIKEY123456789")) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            resp.getWriter().write("{\"error\":\"Invalid API key\"}");
            return;
        }

         */

        // --- end API key check ---

        Map<String, Object> responseJson = new HashMap<>();

        try (Connection conn = DBConfig.getConnection()) {
            if (conn == null) {
                resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                responseJson.put("status", "error");
                responseJson.put("message", "Database connection failed");
                resp.getWriter().write(mapper.writeValueAsString(responseJson));
                return;
            }

            // Parse request JSON into a map
            Map<String, Object> payload;
            try {
                payload = mapper.readValue(req.getReader(), Map.class);
            } catch (Exception ex) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                responseJson.put("status", "error");
                responseJson.put("message", "Invalid JSON payload: " + ex.getMessage());
                resp.getWriter().write(mapper.writeValueAsString(responseJson));
                return;
            }

            // Validate mandatory fields
            String empNoStr = payload.get("emp_no") != null ? payload.get("emp_no").toString() : null;
            String dateStr = payload.get("attendance_date") != null ? payload.get("attendance_date").toString() : null;

            if (empNoStr == null || dateStr == null) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                responseJson.put("status", "error");
                responseJson.put("message", "Missing required fields: emp_no, attendance_date");
                resp.getWriter().write(mapper.writeValueAsString(responseJson));
                return;
            }

            int empNo = Integer.parseInt(empNoStr);
            java.sql.Date attDate = java.sql.Date.valueOf(dateStr);

            // --- Check if manual entry (admin override) ---
            String inTimeStr = payload.get("in_time") != null ? payload.get("in_time").toString() : null;
            String outTimeStr = payload.get("out_time") != null ? payload.get("out_time").toString() : null;

            if (inTimeStr != null && outTimeStr != null) {
                // ========== ADMIN MANUAL ENTRY MODE ==========
                LocalTime inTime = parseFlexibleTime(inTimeStr);
                LocalTime outTime = parseFlexibleTime(outTimeStr);

                // Check if record exists
                String checkSql = "SELECT in_time FROM attendance WHERE emp_no=? AND attendance_date=?";
                try (PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
                    checkStmt.setInt(1, empNo);
                    checkStmt.setDate(2, attDate);
                    ResultSet rs = checkStmt.executeQuery();

                    if (rs.next()) {
                        // --- Record exists: preserve stored in_time ---
                        LocalTime existingInTime = rs.getTime("in_time").toLocalTime();

                        long minutesDiff = Duration.between(existingInTime,
                                outTime.isBefore(existingInTime) ? outTime.plusHours(24) : outTime).toMinutes();
                        double totalHours = Math.max(0, minutesDiff / 60.0);
                        BigDecimal totalRounded = BigDecimal.valueOf(totalHours).setScale(2, RoundingMode.HALF_UP);

                        String updateSql = "UPDATE attendance SET out_time=?, total_hours=? WHERE emp_no=? AND attendance_date=?";
                        try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
                            updateStmt.setTime(1, java.sql.Time.valueOf(outTime));
                            updateStmt.setBigDecimal(2, totalRounded);
                            updateStmt.setInt(3, empNo);
                            updateStmt.setDate(4, attDate);
                            updateStmt.executeUpdate();
                        }

                        System.out.println("[DEBUG Manual Update] emp=" + empNo + " date=" + attDate +
                                " in=" + existingInTime + " out=" + outTime + " hrs=" + totalRounded);

                        resp.setStatus(HttpServletResponse.SC_OK);
                        responseJson.put("status", "success");
                        responseJson.put("message", "Manual entry updated for employee " + empNo);

                    } else {
                        // --- No record: insert fresh manual record with given in/out ---
                        long minutesDiff = Duration.between(inTime,
                                outTime.isBefore(inTime) ? outTime.plusHours(24) : outTime).toMinutes();
                        double totalHours = Math.max(0, minutesDiff / 60.0);
                        BigDecimal totalRounded = BigDecimal.valueOf(totalHours).setScale(2, RoundingMode.HALF_UP);

                        String insertSql = "INSERT INTO attendance(emp_no, attendance_date, in_time, out_time, total_hours) VALUES (?,?,?,?,?)";
                        try (PreparedStatement insertStmt = conn.prepareStatement(insertSql)) {
                            insertStmt.setInt(1, empNo);
                            insertStmt.setDate(2, attDate);
                            insertStmt.setTime(3, java.sql.Time.valueOf(inTime));
                            insertStmt.setTime(4, java.sql.Time.valueOf(outTime));
                            insertStmt.setBigDecimal(5, totalRounded);
                            insertStmt.executeUpdate();
                        }

                        System.out.println("[DEBUG Manual Insert] emp=" + empNo + " date=" + attDate +
                                " in=" + inTime + " out=" + outTime + " hrs=" + totalRounded);

                        resp.setStatus(HttpServletResponse.SC_CREATED);
                        responseJson.put("status", "success");
                        responseJson.put("message", "Manual entry inserted for employee " + empNo);
                    }
                }

            } else {
                // ========== NORMAL AUTO SWIPE MODE ==========
                LocalDateTime now = LocalDateTime.now();
                java.sql.Time scanTime = java.sql.Time.valueOf(now.toLocalTime());
                LocalTime cutoff = LocalTime.of(6, 0); // 6 AM cutoff

                // Check existing record
                String checkSql = "SELECT in_time, out_time FROM attendance WHERE emp_no=? AND attendance_date=?";
                try (PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
                    checkStmt.setInt(1, empNo);
                    checkStmt.setDate(2, attDate);
                    ResultSet rs = checkStmt.executeQuery();

                    if (rs.next()) {
                        // Existing record -> preserve in_time
                        LocalTime inTime = rs.getTime("in_time").toLocalTime();
                        LocalTime outTime = scanTime.toLocalTime();

                        if (outTime.isBefore(inTime) || outTime.isBefore(cutoff)) {
                            // Normal update
                            long minutesDiff = Duration.between(inTime,
                                    outTime.isBefore(inTime) ? outTime.plusHours(24) : outTime).toMinutes();
                            double totalHours = Math.max(0, minutesDiff / 60.0);
                            BigDecimal totalRounded = BigDecimal.valueOf(totalHours).setScale(2, RoundingMode.HALF_UP);

                            String updateSql = "UPDATE attendance SET out_time=?, total_hours=? WHERE emp_no=? AND attendance_date=?";
                            try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
                                updateStmt.setTime(1, scanTime);
                                updateStmt.setBigDecimal(2, totalRounded);
                                updateStmt.setInt(3, empNo);
                                updateStmt.setDate(4, attDate);
                                updateStmt.executeUpdate();
                            }

                            System.out.println("[DEBUG Auto Update] emp=" + empNo + " date=" + attDate +
                                    " in=" + inTime + " out=" + outTime + " hrs=" + totalRounded);

                            resp.setStatus(HttpServletResponse.SC_OK);
                            responseJson.put("status", "success");
                            responseJson.put("message", "Out time updated for employee " + empNo);
                        } else {
                            // Crossed cutoff → close yesterday, start new record
                            long minutesDiffFinal = Duration.between(inTime, cutoff).toMinutes();
                            double totalHoursFinal = Math.max(0, minutesDiffFinal / 60.0);
                            BigDecimal totalRoundedFinal = BigDecimal.valueOf(totalHoursFinal).setScale(2, RoundingMode.HALF_UP);

                            String updateSql = "UPDATE attendance SET out_time=?, total_hours=? WHERE emp_no=? AND attendance_date=?";
                            try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
                                updateStmt.setTime(1, java.sql.Time.valueOf(cutoff));
                                updateStmt.setBigDecimal(2, totalRoundedFinal);
                                updateStmt.setInt(3, empNo);
                                updateStmt.setDate(4, attDate);
                                updateStmt.executeUpdate();
                            }

                            LocalDate newDate = attDate.toLocalDate().plusDays(1);
                            String insertSql = "INSERT INTO attendance(emp_no, attendance_date, in_time, out_time, total_hours) VALUES (?,?,?,?,?)";
                            try (PreparedStatement insertStmt = conn.prepareStatement(insertSql)) {
                                insertStmt.setInt(1, empNo);
                                insertStmt.setDate(2, java.sql.Date.valueOf(newDate));
                                insertStmt.setTime(3, scanTime);
                                insertStmt.setTime(4, scanTime);
                                insertStmt.setBigDecimal(5, BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
                                insertStmt.executeUpdate();
                            }

                            System.out.println("[DEBUG Auto Split] Closed " + attDate + " at cutoff 6AM | New day=" + newDate);

                            resp.setStatus(HttpServletResponse.SC_CREATED);
                            responseJson.put("status", "success");
                            responseJson.put("message", "Shift crossed cutoff. Previous day closed, new record created.");
                        }

                    } else {
                        // First entry
                        String insertSql = "INSERT INTO attendance(emp_no, attendance_date, in_time, out_time, total_hours) VALUES (?,?,?,?,?)";
                        try (PreparedStatement insertStmt = conn.prepareStatement(insertSql)) {
                            insertStmt.setInt(1, empNo);
                            insertStmt.setDate(2, attDate);
                            insertStmt.setTime(3, scanTime);
                            insertStmt.setTime(4, scanTime);
                            insertStmt.setBigDecimal(5, BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
                            insertStmt.executeUpdate();
                        }

                        System.out.println("[DEBUG Auto Insert] emp=" + empNo + " date=" + attDate + " in/out=" + scanTime);

                        resp.setStatus(HttpServletResponse.SC_CREATED);
                        responseJson.put("status", "success");
                        responseJson.put("message", "In+Out time marked (first scan) for employee " + empNo);
                    }
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            responseJson.put("status", "error");
            responseJson.put("message", e.getMessage());
        }

        resp.getWriter().write(mapper.writeValueAsString(responseJson));
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");

        // --- 🔑 API key check (added) ---//CORSFilter.java implemented
       /* String apiKey = req.getHeader("X-API-KEY");
        if (apiKey == null || !apiKey.equals("APIKEY123456789")) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            resp.getWriter().write("{\"error\":\"Invalid API key\"}");
            return;
        }

        */
        // --- end API key check ---

        try (Connection con = DBConfig.getConnection()) {
            String pathInfo = req.getPathInfo(); // /{emp_no}/{date}
            if (pathInfo == null || pathInfo.split("/").length != 3) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.getWriter().write("{\"error\":\"Invalid URL. Use /attendance/{emp_no}/{yyyy-MM-dd}\"}");
                return;
            }

            String[] parts = pathInfo.split("/");
            int emp_no = Integer.parseInt(parts[1]);
            java.sql.Date date = java.sql.Date.valueOf(parts[2]);

            Map<String, Object> payload = mapper.readValue(req.getReader(), Map.class);

            java.sql.Time in_time = payload.get("in_time") == null ? null :
                    java.sql.Time.valueOf(payload.get("in_time").toString().length() == 5 ?
                            payload.get("in_time").toString() + ":00" : payload.get("in_time").toString());

            java.sql.Time out_time = payload.get("out_time") == null ? null :
                    java.sql.Time.valueOf(payload.get("out_time").toString().length() == 5 ?
                            payload.get("out_time").toString() + ":00" : payload.get("out_time").toString());

            double total_hours = payload.get("total_hours") == null ? 0 :
                    Double.parseDouble(payload.get("total_hours").toString());

            String update = "UPDATE attendance SET in_time=?, out_time=?, total_hours=? WHERE emp_no=? AND attendance_date=?";
            try (PreparedStatement ps = con.prepareStatement(update)) {
                ps.setTime(1, in_time);
                ps.setTime(2, out_time);
                ps.setDouble(3, total_hours);
                ps.setInt(4, emp_no);
                ps.setDate(5, date);
                int affected = ps.executeUpdate();
                if (affected > 0) {
                    resp.getWriter().write("{\"message\":\"Attendance updated successfully\"}");
                } else {
                    resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                    resp.getWriter().write("{\"error\":\"Attendance not found\"}");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().write("{\"error\":\"" + e.getMessage() + "\"}");
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");

        // --- 🔑 API key check (added) ---//CORSFilter.java implemented, so disabling
        /* String apiKey = req.getHeader("X-API-KEY");
        if (apiKey == null || !apiKey.equals("APIKEY123456789")) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            resp.getWriter().write("{\"error\":\"Invalid API key\"}");
            return;
        }

         */
        // --- end API key check ---

        try (Connection con = DBConfig.getConnection()) {
            String pathInfo = req.getPathInfo();
            if (pathInfo == null || pathInfo.split("/").length != 3) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.getWriter().write("{\"error\":\"Invalid URL. Use /attendance/{emp_no}/{yyyy-MM-dd}\"}");
                return;
            }

            String[] parts = pathInfo.split("/");
            int emp_no = Integer.parseInt(parts[1]);
            java.sql.Date date = java.sql.Date.valueOf(parts[2]);

            String delete = "DELETE FROM attendance WHERE emp_no=? AND attendance_date=?";
            try (PreparedStatement ps = con.prepareStatement(delete)) {
                ps.setInt(1, emp_no);
                ps.setDate(2, date);
                int affected = ps.executeUpdate();
                if (affected > 0) {
                    resp.getWriter().write("{\"message\":\"Attendance deleted successfully\"}");
                } else {
                    resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                    resp.getWriter().write("{\"error\":\"Attendance not found\"}");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().write("{\"error\":\"" + e.getMessage() + "\"}");
        }
    }

    private Map<String, Object> extractAttendance(ResultSet rs) throws SQLException {
        Map<String, Object> rec = new HashMap<>();
        rec.put("id", rs.getInt("id"));
        rec.put("emp_no", rs.getInt("emp_no"));
        rec.put("attendance_date", rs.getDate("attendance_date").toString());
        rec.put("in_time", rs.getTime("in_time") != null ? rs.getTime("in_time").toString() : null);
        rec.put("out_time", rs.getTime("out_time") != null ? rs.getTime("out_time").toString() : null);
        rec.put("total_hours", rs.getDouble("total_hours"));
        return rec;
    }
}
