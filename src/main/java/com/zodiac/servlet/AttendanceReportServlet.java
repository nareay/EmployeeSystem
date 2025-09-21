package com.zodiac.servlet;

import com.zodiac.util.DBConfig;
import org.json.JSONArray;
import org.json.JSONObject;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.*;

@WebServlet("/api/attendance-report")
public class AttendanceReportServlet extends HttpServlet {

    private static final String API_KEY = "APIKEY123456789";

    // --- Check API key ---
    private boolean isAuthorized(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String key = req.getHeader("X-API-KEY");
        if (key == null || !API_KEY.equals(key)) {
            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
            resp.getWriter().write("{\"error\":\"Forbidden: Invalid API key\"}");
            return false;
        }
        return true;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        if (!isAuthorized(req, resp)) return;

        PrintWriter out = resp.getWriter();

        String empNoStr = req.getParameter("emp_no");
        String monthStr = req.getParameter("month");
        String yearStr = req.getParameter("year");

        if (empNoStr == null || empNoStr.isEmpty()) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.write("{\"error\":\"Employee number required\"}");
            return;
        }

        if (monthStr == null || yearStr == null) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.write("{\"error\":\"Month and year required\"}");
            return;
        }

        int empNo = Integer.parseInt(empNoStr);
        int month = Integer.parseInt(monthStr);
        int year = Integer.parseInt(yearStr);

        JSONArray reportArray = new JSONArray();

        try (Connection conn = DBConfig.getConnection()) {
            if (conn == null) {
                resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                out.write("{\"error\":\"Database connection failed\"}");
                return;
            }

            String sql = "SELECT a.attendance_date, a.in_time, a.out_time, a.total_hours, e.salary_per_hour " +
                    "FROM attendance a " +
                    "JOIN employee_details e ON a.emp_no = e.emp_no " +
                    "WHERE a.emp_no = ? AND MONTH(a.attendance_date) = ? AND YEAR(a.attendance_date) = ? " +
                    "ORDER BY a.attendance_date";

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, empNo);
                ps.setInt(2, month);
                ps.setInt(3, year);

                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        JSONObject obj = new JSONObject();
                        obj.put("attendance_date", rs.getDate("attendance_date") != null ? rs.getDate("attendance_date").toString() : "");
                        obj.put("in_time", rs.getString("in_time") != null ? rs.getString("in_time") : "");
                        obj.put("out_time", rs.getString("out_time") != null ? rs.getString("out_time") : "");
                        obj.put("total_hours", rs.getObject("total_hours") != null ? rs.getDouble("total_hours") : 0.0);
                        obj.put("salary_per_hour", rs.getObject("salary_per_hour") != null ? rs.getDouble("salary_per_hour") : 0.0);

                        reportArray.put(obj);
                    }
                }
            }

            out.write(reportArray.toString());

        } catch (Exception e) {
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            out.write("{\"error\":\"" + e.getMessage() + "\"}");
        }
    }
}
