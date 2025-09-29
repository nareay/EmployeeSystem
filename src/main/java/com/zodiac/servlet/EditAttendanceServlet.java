package com.zodiac.servlet;
import com.zodiac.util.DBConfig;
import org.json.JSONArray;
import org.json.JSONObject;
import com.zodiac.util.DBUtilMySQL;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.*;
import java.sql.*;

public class EditAttendanceServlet extends HttpServlet {

    //private static final String API_KEY = "APIKEY123456789"; //CORSFilter.java implemented
    /*
    // 🔹 Utility: validate API key
    private boolean validateApiKey(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String apiKey = req.getHeader("X-API-KEY");
        if (apiKey == null || !apiKey.equals(API_KEY)) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            resp.setContentType("application/json;charset=UTF-8");
            resp.getWriter().write("{\"error\":\"Invalid or missing API key\"}");
            return false;
        }
        return true;
    }

     */

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        //if (!validateApiKey(req, resp)) return; //CORSFilter.java implemented

        String date = req.getParameter("date"); // yyyy-MM-dd
        if (date == null || date.isEmpty()) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write("{\"error\":\"date parameter required\"}");
            return;
        }

        resp.setContentType("application/json;charset=UTF-8");
        JSONArray arr = new JSONArray();

        String sql = "SELECT e.emp_no, e.first_name, e.last_name, " +
                "IFNULL(a.in_time, '00:00:00') AS in_time, " +
                "IFNULL(a.out_time, '00:00:00') AS out_time, " +
                "IFNULL(a.total_hours, 0) AS total_hours, " +
                "? AS attendance_date " +
                "FROM employee_details e " +
                "LEFT JOIN attendance a ON e.emp_no = a.emp_no AND a.attendance_date = ? " +
                "ORDER BY e.emp_no";

        try (Connection con = DBUtilMySQL.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, date); // alias
            ps.setString(2, date); // join condition
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                JSONObject obj = new JSONObject();
                obj.put("emp_no", rs.getInt("emp_no"));
                obj.put("first_name", rs.getString("first_name"));
                obj.put("last_name", rs.getString("last_name"));
                obj.put("in_time", rs.getString("in_time"));
                obj.put("out_time", rs.getString("out_time"));
                obj.put("total_hours", rs.getDouble("total_hours"));
                obj.put("attendance_date", rs.getString("attendance_date"));
                arr.put(obj);
            }

        } catch (Exception e) {
            throw new ServletException(e);
        }

        try (PrintWriter out = resp.getWriter()) {
            out.print(arr.toString());
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        PrintWriter out = resp.getWriter();

        // --- API Key check ---//CORSFilter.java implemented
        /*
        String apiKey = req.getHeader("X-API-KEY");
        if (apiKey == null || !apiKey.equals("APIKEY123456789")) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            out.write("{\"error\":\"Invalid API key\"}");
            return;
        }
        */
        // --- Extract emp_no and date from URL path ---
        String pathInfo = req.getPathInfo(); // e.g. /3/2025-09-18
        if (pathInfo == null || pathInfo.split("/").length < 3) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.write("{\"error\":\"Invalid URL. Use /edit-attendance/{emp_no}/{yyyy-MM-dd}\"}");
            return;
        }

        String[] parts = pathInfo.split("/");
        int empNo = Integer.parseInt(parts[1]);
        String attendanceDate = parts[2];

        // --- Parse JSON body ---
        String body = req.getReader().lines().reduce("", (acc, line) -> acc + line);
        JSONObject json = new JSONObject(body);

        String inTime = json.optString("in_time", null);
        String outTime = json.optString("out_time", null);
        double totalHours = json.optDouble("total_hours", 0);

        try (Connection conn = DBConfig.getConnection()) {
            String sql = "UPDATE attendance SET in_time=?, out_time=?, total_hours=? " +
                    "WHERE emp_no=? AND attendance_date=?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, inTime);
                ps.setString(2, outTime);
                ps.setDouble(3, totalHours);
                ps.setInt(4, empNo);
                ps.setString(5, attendanceDate);

                int rows = ps.executeUpdate();
                if (rows > 0) {
                    out.write("{\"message\":\"Attendance updated successfully\"}");
                } else {
                    resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                    out.write("{\"error\":\"Record not found\"}");
                }
            }
        } catch (Exception e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            out.write("{\"error\":\"" + e.getMessage() + "\"}");
        }
    }

}
